package moe.melody.music.music

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Adapter that lets LX (`lx` script protocol) source scripts run alongside native
 * MusicFree plugins. Only playback link resolution (`musicUrl`) is bridged; search,
 * lyric and other non-supported methods intentionally return null so callers fall
 * back to search-capable plugins.
 */
object LxSourceRuntime {
    private const val TAG = "LxSource"

    private val mutex = Mutex()
    private val loadedHashes = ConcurrentHashMap<String, Int>()
    private val platformCache = ConcurrentHashMap<String, List<String>>()
    private val lastPlatforms = ConcurrentHashMap<String, String>()
    private val idLookupCache = ConcurrentHashMap<String, Pair<Long, JSONObject>>()

    private const val ID_LOOKUP_TTL_MS = 15 * 60 * 1000L

    private val DEFAULT_PLATFORM_ORDER = listOf("kw", "mg", "wy", "kg", "tx")

    fun isLxScript(code: String): Boolean {
        if (code.isBlank()) return false
        return code.contains("lx.EVENT_NAMES") ||
            code.contains("globalThis.lx") ||
            Regex("""(?<![\w$])lx\s*\.\s*on\s*\(""").containsMatchIn(code)
    }

    fun clearCache() {
        loadedHashes.clear()
        platformCache.clear()
        lastPlatforms.clear()
        idLookupCache.clear()
    }

    fun lastPlatform(pluginId: String): String = lastPlatforms[pluginId].orEmpty()

    fun declaredPlatforms(plugin: MusicFreePlugin): List<String> {
        platformCache[plugin.id]?.takeIf { it.isNotEmpty() }?.let { return it }
        return parsePlatforms(plugin.lxSourcesJson)
    }

    private fun parsePlatforms(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        return orderedPlatforms(obj.keys().asSequence().toList())
    }

    private fun orderedPlatforms(declared: List<String>): List<String> {
        val set = declared.toCollection(LinkedHashSet())
        val result = LinkedHashSet<String>()
        DEFAULT_PLATFORM_ORDER.forEach { if (it in set) result.add(it) }
        declared.forEach { if (it.isNotBlank()) result.add(it) }
        return result.toList()
    }

    private fun parseObj(raw: String?): JSONObject? {
        if (raw.isNullOrBlank() || raw == "null") return null
        val first = runCatching { JSONTokener(raw).nextValue() }.getOrNull() ?: return null
        return when (first) {
            is JSONObject -> first
            is String -> runCatching { JSONObject(first) }.getOrNull()
            else -> null
        }
    }

    private fun quote(raw: String): String = JSONObject.quote(raw)

    suspend fun loadPlugin(plugin: MusicFreePlugin): Boolean {
        if (loadedHashes[plugin.id] == plugin.code.hashCode()) return true
        return mutex.withLock {
            if (loadedHashes[plugin.id] == plugin.code.hashCode()) return@withLock true
            val script = "window.__lxLoad && window.__lxLoad(" +
                "${quote(plugin.id)},${quote(plugin.code)})"
            val obj = parseObj(MusicFreeRuntime.evalShared(script, 25_000L))
            if (obj == null || !obj.optBoolean("ok", false)) {
                Log.w(TAG, "load failed name=${plugin.name} err=${obj?.optString("error")}")
                return@withLock false
            }
            loadedHashes[plugin.id] = plugin.code.hashCode()
            val sources = obj.optJSONObject("sources") ?: JSONObject()
            val platforms = orderedPlatforms(sources.keys().asSequence().toList())
            platformCache[plugin.id] = platforms
            if (platforms.isNotEmpty() && plugin.lxSourcesJson != sources.toString()) {
                MusicFreePluginStore.updateLxSources(plugin.id, sources.toString())
            }
            Log.i(TAG, "loaded ${plugin.displayName} status=${obj.optBoolean("status")} platforms=$platforms")
            true
        }
    }

    /** Probes an LX script during import so declared platforms can be stored immediately. */
    suspend fun probeSources(code: String): String {
        if (!isLxScript(code)) return ""
        val tmpId = "lx_probe_" + Integer.toHexString(code.hashCode())
        val script = "window.__lxLoad && window.__lxLoad(${quote(tmpId)},${quote(code)})"
        val obj = parseObj(MusicFreeRuntime.evalShared(script, 25_000L))
        MusicFreeRuntime.evalShared(
            "(window.__lxClearOne && window.__lxClearOne(${quote(tmpId)}), true)",
            5_000L,
        )
        if (obj == null || !obj.optBoolean("ok", false)) return ""
        return (obj.optJSONObject("sources") ?: return "").toString()
    }

    suspend fun supportsMethod(pluginId: String, method: String): Boolean {
        if (method != "getMediaSource") return false
        val plugin = MusicFreePluginStore.pluginById(pluginId) ?: return false
        if (!loadPlugin(plugin)) return false
        return declaredPlatforms(plugin).isNotEmpty()
    }

    private fun qualityType(raw: String): String = when (raw.lowercase()) {
        "flac", "super", "lossless", "master", "hi-res", "highres", "dolby", "hires" -> "flac"
        "320k", "high" -> "320k"
        "128k", "low", "standard" -> "128k"
        else -> "320k"
    }

    private fun decodeEntities(s: String): String {
        var out = s.replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("\\\\u0026", "&")
            .replace("\\u0026", "&")
        out = Regex("""&#(\d+);""").replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.let { code ->
                runCatching { String(Character.toChars(code)) }.getOrNull() ?: m.value
            } ?: m.value
        }
        return out
    }

    private fun normText(s: String): String =
        decodeEntities(s).lowercase(Locale.ROOT)
            .replace(Regex("""[\s\-—_·.,，。、/\\()（）\[\]【】\u300a\u300b"'!！?？~～:：]+"""), "")

    private fun normBase(s: String): String {
        var t = decodeEntities(s).trim()
        t = t.replace(Regex("""[（(][^）)]*[）)]\s*$"""), "").trim()
        val idx = t.indexOf("-《")
        if (idx > 0) t = t.substring(0, idx)
        return normText(t)
    }

    private fun artistMatches(reqArtist: String, candSinger: String): Boolean {
        if (reqArtist.isBlank()) return true
        val parts = reqArtist.split(Regex("""[/、,，;；\s]+"""))
            .map { normText(it) }.filter { it.isNotEmpty() }
        val cs = normText(candSinger)
        return cs.isNotEmpty() && parts.any { it in cs }
    }

    private fun scoreCandidate(
        reqTitle: String,
        reqArtist: String,
        durSec: Int,
        song: String,
        singer: String,
        dur: Int,
    ): Int {
        if (song.isBlank() || !artistMatches(reqArtist, singer)) return -1
        if ("伴奏" !in reqTitle && "伴奏" in song) return -1
        val exact = normText(reqTitle).let { it.isNotEmpty() && it == normText(song) }
        val baseOk = exact || (normBase(reqTitle).isNotEmpty() && normBase(reqTitle) == normBase(song))
        if (!baseOk) return -1
        var score = if (exact) 100 else 65
        if (durSec in 1..1800 && dur in 1..1800) {
            val diff = abs(dur - durSec)
            if (exact) {
                if (diff > 25) score -= 25
                if (diff <= 3) score += 10
            }
        }
        if (!exact) {
            val extra = (decodeEntities(song).length - decodeEntities(reqTitle).length).coerceAtLeast(0)
            if (extra > 10) score -= 15
        }
        return score
    }

    private class KwCandidate(val rid: String, val score: Int)

    private fun httpGetText(url: String, timeoutMs: Int = 4000): String? {
        val client = HttpClient.clientFor(connectMs = timeoutMs, readMs = timeoutMs)
        return client.newCall(
            Request.Builder().url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                .build(),
        ).execute().use { response ->
            if (response.code() !in 200..299) null else response.body()?.string()
        }
    }

    private fun collectOiapi(title: String, artist: String, durSec: Int, n: Int, best: KwCandidate?): KwCandidate? {
        val q = URLEncoder.encode(listOf(title, artist).filter { it.isNotBlank() }.joinToString(" "), "UTF-8")
        val raw = runCatching { httpGetText("https://oiapi.net/api/Kuwo?msg=$q&n=$n&br=7", 4500) }.getOrNull() ?: return best
        val data = runCatching { JSONObject(raw).optJSONObject("data") }.getOrNull() ?: return best
        val rid = data.optString("rid").filter { it.isDigit() }
        if (rid.isEmpty() || rid.length > 12) return best
        val song = data.optString("song")
        val singer = data.optString("singer")
        val dur = data.optString("time").toDoubleOrNull()?.toInt() ?: 0
        val sc = scoreCandidate(title, artist, durSec, song, singer, dur)
        if (sc < 60) return best
        if (best == null || sc > best.score) return KwCandidate(rid, sc)
        return best
    }

    private fun collectKuwoRS(title: String, artist: String, durSec: Int, best: KwCandidate?): KwCandidate? {
        val q = URLEncoder.encode(title, "UTF-8")
        val raw = runCatching {
            httpGetText("http://search.kuwo.cn/r.s?client=kt&all=$q&pn=0&rn=20&ft=music&rformat=json&encoding=utf8", 4500)
        }.getOrNull() ?: return best
        val arr = runCatching { JSONObject(raw.replace('\'', '"')).optJSONArray("abslist") }.getOrNull() ?: return best
        var cur = best
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rid = o.optString("MP3RID").filter { it.isDigit() }
            if (rid.isEmpty() || rid.length > 12) continue
            val song = o.optString("NAME")
            val singer = o.optString("ARTIST")
            val dur = o.optString("DURATION").toDoubleOrNull()?.toInt() ?: 0
            val sc = scoreCandidate(title, artist, durSec, song, singer, dur)
            val bestScore = cur?.score
            if (sc >= 60 && (bestScore == null || sc > bestScore)) cur = KwCandidate(rid, sc)
        }
        return cur
    }

    /** Resolves a real Kuwo numeric rid so ID-based LX scripts (e.g. allinone) can call providers. */
    private suspend fun resolveKuwoRid(title: String, artist: String, durSec: Int): String? {
        val key = "${normText(title)}|${normText(artist)}"
        idLookupCache[key]?.let { (ts, obj) ->
            if (System.currentTimeMillis() - ts < ID_LOOKUP_TTL_MS) return obj.optString("rid").ifBlank { null }
        }
        return withContext(Dispatchers.IO) {
            withTimeoutOrNull(9500L) {
                var best: KwCandidate? = null
                best = collectOiapi(title, artist, durSec, 1, best)
                if (best == null || best.score < 105) best = collectOiapi(title, artist, durSec, 2, best)
                if (best == null || best.score < 100) best = collectKuwoRS(title, artist, durSec, best)
                val rid = best?.rid
                if (!rid.isNullOrBlank()) {
                    idLookupCache[key] = System.currentTimeMillis() to JSONObject().put("rid", rid)
                }
                rid
            }
        }
    }

    private suspend fun buildMusicInfo(item: JSONObject, platform: String): JSONObject? {
        val title = item.optString("name").ifBlank { item.optString("title") }
            .ifBlank { item.optJSONObject("musicInfo")?.optString("name").orEmpty() }.trim()
        if (title.isBlank()) return null
        val artist = item.optString("singer").ifBlank { item.optString("artist") }
            .ifBlank { item.optJSONObject("musicInfo")?.optString("singer").orEmpty() }.trim()
        val out = JSONObject()
            .put("name", title)
            .put("songName", title)
            .put("singer", artist)
            .put("artist", artist)
        val durSec = when {
            item.has("duration") && item.optString("duration").toLongOrNull() != null ->
                (item.optLong("duration").let { if (it > 10000) it / 1000 else it }).toInt()
            else -> 0
        }
        if (durSec in 1..1800) {
            out.put("duration", durSec)
            out.put("interval", "%d:%02d".format(durSec / 60, durSec % 60))
        }
        // Never fabricate song IDs: ID-based LX scripts reject fake IDs at their validators.
        // Supply a real platform-native rid when we can match the song confidently.
        if (platform == "kw") {
            val rid = resolveKuwoRid(title, artist, durSec)
            if (!rid.isNullOrBlank()) {
                out.put("id", rid).put("rid", rid).put("songmid", rid)
            }
        }
        return out
    }

    private fun platformHint(item: JSONObject): String? {
        val raw = item.optString("lxPlatform").ifBlank { item.optString("platform") }.lowercase()
        return when (raw) {
            "wy", "netease", "网易云", "网易云音乐" -> "wy"
            "tx", "qq", "腾讯", "qq音乐" -> "tx"
            "kw", "kuwo", "酷我" -> "kw"
            "kg", "kugou", "酷狗" -> "kg"
            "mg", "migu", "咪咕" -> "mg"
            else -> null
        }
    }

    suspend fun call(plugin: MusicFreePlugin, method: String, args: Array<out Any?>): String? {
        if (method != "getMediaSource") return null
        val item = when (val a = args.firstOrNull()) {
            is JSONObject -> a
            is String -> runCatching { JSONObject(a) }.getOrNull()
            else -> null
        } ?: return null
        val quality = qualityType(args.getOrNull(1)?.toString().orEmpty())

        for (attempt in 0 until 2) {
            if (loadPlugin(plugin)) break
            if (attempt == 1) return null
        }
        val platforms = declaredPlatforms(plugin)
        if (platforms.isEmpty()) return null
        val ordered = ArrayList(platforms)
        platformHint(item)?.let { hint ->
            if (hint in ordered) {
                ordered.remove(hint)
                ordered.add(0, hint)
            }
        }

        val candidates = ordered.take(3)
        Log.i(TAG, "musicUrl start ${item.optString("name")} q=$quality try=$candidates")
        for (platform in candidates) {
            val musicInfo = buildMusicInfo(item, platform) ?: continue
            val script = "window.__lxMusicUrl && window.__lxMusicUrl(" +
                "${quote(plugin.id)},${quote(platform)},${quote(quality)}," +
                "JSON.parse(${quote(musicInfo.toString())}))"
            val result = parseObj(MusicFreeRuntime.evalShared(script, 24_000L))
            val url = result?.optString("url").orEmpty()
            if (url.startsWith("http://") || url.startsWith("https://")) {
                lastPlatforms[plugin.id] = platform
                Log.i(TAG, "musicUrl hit platform=$platform q=$quality")
                return JSONObject()
                    .put("url", url)
                    .put("platform", MusicFreePlatforms.normalize(platform))
                    .put("lxPlatform", platform)
                    .toString()
            }
            val errMsg = result?.optString("error").orEmpty()
            Log.w(TAG, "musicUrl miss platform=$platform err=$errMsg")
        }
        return null
    }
}