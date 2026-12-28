package moe.melody.music.music

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.RenderProcessGoneDetail
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import moe.melody.music.MelodyApp
import okhttp3.MediaType
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

data class LyricoCandidate(
    val platform: String,
    val title: String,
    val artist: String,
    val album: String,
    val payload: String,
) {
    val subtitle: String get() = if (album.isBlank()) artist else "$artist - $album"
}

object LyricoRuntime {
    private const val CALL_TIMEOUT_MS = 30_000L
    private const val LOAD_TIMEOUT_MS = 25_000L
    private const val SHIM_ASSET = "lyrico.js"
    private const val JS_BRIDGE = "LyricoHost"
    private const val SEARCH_PAGE_SIZE = 20
    private const val DEFAULT_CONNECT_MS = 15_000
    private const val DEFAULT_READ_MS = 20_000
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"

    private val seq = AtomicLong(0L)
    private val pending = ConcurrentHashMap<String, CompletableDeferred<String?>>()
    private val loadedKeys = ConcurrentHashMap.newKeySet<String>()
    private val mutex = Mutex()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var webView: WebView? = null

    private var pageReady = CompletableDeferred<Unit>()

    private const val HOST_APIS_JSON = "[\"app.info\",\"app.userAgent\",\"runtime.info\",\"cache.get\"," +
        "\"cache.set\",\"cache.remove\",\"cache.clear\",\"crypto.md5\",\"crypto.aesEcbPkcs5EncryptBase64\"," +
        "\"crypto.aesEcbPkcs5EncryptHex\",\"crypto.aesEcbPkcs5DecryptBase64ToText\",\"base64.encodeText\"," +
        "\"base64.decodeText\",\"base64.encodeUrlText\",\"base64.decodeUrlText\",\"base64.dropBytes\"," +
        "\"bytes.xor\",\"bytes.xorBase64\",\"compression.inflateBytesToText\"," +
        "\"compression.inflateBase64ToText\",\"http.getText\",\"http.postText\",\"http.get\",\"http.post\"," +
        "\"http.getBytes\",\"http.postBytesResponse\",\"log.debug\",\"log.warn\",\"log.error\"]"

    private val runtimeInfoJson: String by lazy {
        JSONObject()
            .put("pluginApiVersion", 5)
            .put("hostApiVersion", 5)
            .put("supportedScriptTypes", JSONArray(listOf("script", "module")))
            .put("engine", "webview")
            .put("engineVersion", runCatching { WebView.getCurrentWebViewPackage()?.versionName }.getOrNull().orEmpty())
            .put("supportedHostApis", JSONArray(HOST_APIS_JSON))
            .toString()
    }

    suspend fun search(plugin: LyricoPlugin, song: Song): List<LyricoCandidate> {
        mutex.lock()
        try {
            return searchLocked(plugin, song)
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun searchLocked(plugin: LyricoPlugin, song: Song): List<LyricoCandidate> {
        val keyword = listOf(song.name, song.artistText)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
        if (keyword.isBlank()) return emptyList()
        if (!ensureLoaded(plugin)) return emptyList()
        val request = JSONObject()
            .put("keyword", keyword)
            .put("page", 1)
            .put("pageSize", SEARCH_PAGE_SIZE)
            .put("separator", "/")
            .put("metadata", false)
            .put("config", JSONObject(plugin.config))
        val raw = call(plugin.id, "searchSongs", request) ?: return emptyList()
        val array = jsonArray(raw) ?: return emptyList()
        val result = ArrayList<LyricoCandidate>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val title = item.optString("title").trim()
            if (title.isBlank()) continue
            result += LyricoCandidate(
                platform = plugin.platform,
                title = title,
                artist = item.optString("artist").trim(),
                album = item.optString("album").trim(),
                payload = item.toString(),
            )
        }
        return result
    }

    suspend fun lyrics(plugin: LyricoPlugin, candidate: LyricoCandidate): LyricResult? {
        mutex.lock()
        try {
            return lyricsLocked(plugin, candidate)
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun lyricsLocked(plugin: LyricoPlugin, candidate: LyricoCandidate): LyricResult? {
        if (!ensureLoaded(plugin)) return null
        val request = JSONObject()
            .put("song", JSONObject(candidate.payload))
            .put("page", 1)
            .put("pageSize", 5)
            .put("separator", "/")
            .put("config", JSONObject(plugin.config))
        val raw = call(plugin.id, "getLyrics", request) ?: return null
        val array = jsonArrayOrWrap(raw) ?: return null
        val first = array.optJSONObject(0) ?: return null
        return LyricoLyrics.toResult(first)
    }

    /**
     * Background auto-lyric lookup using a Lyrico lyric plugin.
     * Calls `getLyrics` with a `local-song` placeholder so plugins run their internal search+lyric chain,
     * then picks the candidate whose title/artist actually match and that carries LRC timestamps.
     */
    suspend fun autoLyrics(plugin: LyricoPlugin, song: Song): LyricResult? {
        mutex.lock()
        try {
            if (!ensureLoaded(plugin)) return null
            val reqSong = JSONObject()
                .put("id", "local-song")
                .put("title", song.name)
                .put("artist", song.artistText)
            if (song.album.isNotBlank()) reqSong.put("album", song.album)
            val request = JSONObject()
                .put("song", reqSong)
                .put("page", 1)
                .put("pageSize", 6)
                .put("separator", "/")
                .put("config", JSONObject(plugin.config))
            val raw = runCatching { call(plugin.id, "getLyrics", request) }.getOrNull()
            val array = jsonArrayOrWrap(raw)
            val picked = pickBestLyric(array, song)
            if (picked != null) return picked

            // Fallback for plugins that require a real platform song id in `song`.
            val candidates = runCatching { searchLocked(plugin, song) }.getOrDefault(emptyList())
            val ranked = candidates.sortedByDescending { titleArtistScore(it.title, it.artist, song) }
            for (candidate in ranked.take(3)) {
                if (titleArtistScore(candidate.title, candidate.artist, song) < 40) continue
                val result = runCatching { lyricsLocked(plugin, candidate) }.getOrNull() ?: continue
                if (hasTimestamps(result)) return result
            }
            return null
        } finally {
            mutex.unlock()
        }
    }

    private fun pickBestLyric(array: JSONArray?, song: Song): LyricResult? {
        if (array == null || array.length() == 0) return null
        data class Scored(val score: Int, val result: LyricResult)
        val scored = ArrayList<Scored>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val result = runCatching { LyricoLyrics.toResult(item) }.getOrNull() ?: continue
            if (!hasTimestamps(result)) continue
            val tags = item.optJSONObject("tags")
            val ti = tags?.optString("ti").orEmpty().ifBlank { item.optString("title") }
            val ar = tags?.optString("ar").orEmpty().ifBlank { item.optString("artist") }
            val taScore = titleArtistScore(ti, ar, song)
            // If the plugin reports a title, never accept lyrics for a completely different song.
            if (ti.isNotBlank() && taScore < 20) continue
            val raw = result.lyric
            val wordBonus = when {
                raw.contains(WORD_TIME_TAG) -> 25
                item.optString("type") == "rawTtml" -> 20
                else -> 0
            }
            scored += Scored(score = taScore + wordBonus, result = result)
        }
        return scored.maxByOrNull { it.score }?.takeIf { it.score >= 35 }?.result
    }

    private fun titleArtistScore(title: String, artist: String, song: Song): Int {
        val titlePart = when {
            title.isBlank() -> 20
            SongText.sameTitle(title, song.name) -> 40
            SongText.sameTitle(baseTitle(title), baseTitle(song.name)) -> 32
            SongText.fold(title).startsWith(SongText.fold(song.name)) &&
                SongText.fold(song.name).isNotEmpty() &&
                SongText.fold(title).length - SongText.fold(song.name).length <= 24 -> 25
            else -> 0
        }
        val artistPart = when {
            artist.isBlank() -> 10
            SongText.shareArtist(SongText.splitArtists(artist), song.artists) || artistMatches(artist, song.artistText) -> 25
            else -> -15
        }
        return titlePart + artistPart
    }

    private fun artistMatches(candidate: String, targetRaw: String): Boolean {
        fun normNames(raw: String): List<String> = raw
            .split(Regex("""[/／、,，;；]+"""))
            .flatMap { part -> listOf(part, part.substringBefore('('), part.substringBefore('（')) }
            .map { SongText.fold(it) }
            .filter { it.length >= 2 }
            .distinct()
        val a = normNames(candidate)
        val b = normNames(targetRaw)
        if (a.isEmpty() || b.isEmpty()) return false
        return a.any { x -> b.any { y -> x == y || (x.length >= 3 && y.length >= 3 && (x.contains(y) || y.contains(x))) } }
    }

    private fun baseTitle(raw: String): String {
        var t = raw.substringBefore('|').trim()
        val cutIdx = listOf(t.indexOf('（'), t.indexOf('('), t.indexOf("-《"), t.indexOf("《"))
            .filter { it > 0 }.minOrNull()
        if (cutIdx != null) t = t.substring(0, cutIdx).trim()
        return t
    }

    private fun hasTimestamps(result: LyricResult): Boolean =
        result.lyric.isNotBlank() &&
            (result.lyric.contains(LRC_LINE_TAG) || result.lyric.trimStart().startsWith("<tt"))

    fun reset() {
        loadedKeys.clear()
        pending.values.forEach { it.complete(null) }
        pending.clear()
        val view = webView
        webView = null
        if (pageReady.isActive) pageReady.complete(Unit)
        pageReady = CompletableDeferred()
        if (view != null) {
            mainHandler.post {
                val _ = runCatching {
                    view.stopLoading()
                    view.destroy()
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureWebView(): WebView? = withContext(Dispatchers.Main) {
        webView ?: runCatching {
            val ready = pageReady
            val context = MelodyApp.instance.applicationContext
            val shim = runCatching {
                context.assets.open(SHIM_ASSET).bufferedReader().use { it.readText() }
            }.getOrDefault("")
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.allowContentAccess = false
                settings.allowFileAccess = false
                @Suppress("DEPRECATION")
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(target: WebView?, loadedUrl: String?) {
                        val finish = {
                            val _ = runCatching { if (ready.isActive) ready.complete(Unit) }
                        }
                        if (shim.isNotBlank()) {
                            evaluateJavascript(shim, { finish() })
                        } else {
                            finish()
                        }
                    }
                    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                        if (webView === view) reset()
                        return true
                    }
                }
                addJavascriptInterface(HostBridge(), JS_BRIDGE)
                loadDataWithBaseURL(
                    "https://lyrico.local/",
                    "<html><body></body></html>",
                    "text/html",
                    "utf-8",
                    null,
                )
            }
        }.getOrNull().also { webView = it }
    }

    private fun jsString(raw: String): String = JSONObject.quote(raw)

    private suspend fun eval(script: String, timeoutMs: Long = CALL_TIMEOUT_MS): String? {
        val view = ensureWebView() ?: return null
        if (withTimeoutOrNull(timeoutMs) { pageReady.await() } == null) return null
        val callId = "ly_${seq.incrementAndGet()}"
        val deferred = CompletableDeferred<String?>()
        pending[callId] = deferred
        val full = buildString {
            append("(function(){var __id=").append(jsString(callId)).append(";")
            append("try{var __r=(").append(script).append(");")
            append("if(__r&&typeof __r.then==='function'){__r.then(function(v){")
            append(JS_BRIDGE).append(".resolve(__id,JSON.stringify(v===undefined?null:v));")
            append("},function(e){").append(JS_BRIDGE).append(".resolve(__id,null);});}")
            append("else{").append(JS_BRIDGE).append(".resolve(__id,JSON.stringify(__r===undefined?null:__r));}")
            append("}catch(e){").append(JS_BRIDGE).append(".resolve(__id,null);}})()")
        }
        val result = try {
            withContext(Dispatchers.Main) {
                if (webView !== view) deferred.complete(null)
                else view.evaluateJavascript(full, null)
            }
            withTimeoutOrNull(timeoutMs) { deferred.await() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            pending.remove(callId)
        }
        return result
    }

    private suspend fun ensureLoaded(plugin: LyricoPlugin): Boolean {
        val entryFile = File(plugin.dir, plugin.entry)
        val key = plugin.id + "@" + plugin.versionCode + "@" + entryFile.lastModified()
        if (key in loadedKeys) return true
        val script = runCatching { buildLoadScript(plugin, entryFile) }.getOrNull() ?: return false
        val ok = eval(script, LOAD_TIMEOUT_MS) == "true"
        if (ok) loadedKeys += key
        return ok
    }

    private fun buildLoadScript(plugin: LyricoPlugin, entryFile: File): String {
        val sb = StringBuilder(256 * 1024)
        sb.append("(function(){var __p=window.__lyricoPlatform(")
        sb.append(jsString(plugin.id)).append(',')
        sb.append(JSONObject(plugin.config).toString()).append(");\n")
        if (plugin.scriptType.equals("module", ignoreCase = true)) {
            val modules = LinkedHashMap<String, Pair<String, List<String>>>()
            val entryRel = relativeModulePath(plugin.dir, entryFile)
            collectModule(plugin.dir, entryRel, modules)
            sb.append("var __mods={\n")
            for ((rel, pair) in modules) {
                sb.append(jsString(rel)).append(":function(module,exports,__req,Platform){\n")
                sb.append(pair.first).append("\n},\n")
            }
            sb.append("};\n")
            sb.append(MODULE_LOADER_RUNTIME)
            sb.append("var __entry=__loadKey(").append(jsString(entryRel)).append(");\n")
            sb.append("var __exp=(__entry&&__entry.default&&typeof __entry.default==='object')?__entry.default:__entry;\n")
            sb.append("var __api={searchSongs:__exp&&typeof __exp.searchSongs==='function'?__exp.searchSongs:null,")
            sb.append("getLyrics:__exp&&typeof __exp.getLyrics==='function'?__exp.getLyrics:null};\n")
        } else {
            val bundle = buildScriptBundle(plugin)
            sb.append("var __api=(function(Platform){\n")
            sb.append(bundle)
            sb.append("\nreturn {searchSongs:typeof searchSongs==='function'?searchSongs:null,")
            sb.append("getLyrics:typeof getLyrics==='function'?getLyrics:null};})(__p);\n")
        }
        sb.append("window.__lyrico=window.__lyrico||{};")
        sb.append("window.__lyrico[").append(jsString(plugin.id)).append("]=__api;")
        sb.append("return !!(typeof __api.getLyrics==='function'||typeof __api.searchSongs==='function');})()")
        return sb.toString()
    }

    private fun buildScriptBundle(plugin: LyricoPlugin): String {
        val code = StringBuilder()
        plugin.includeDirs.forEach { include ->
            val dir = File(plugin.dir, include)
            if (!dir.isDirectory) return@forEach
            dir.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".js") }
                .sortedBy { it.relativeTo(plugin.dir).invariantSeparatorsPath }
                .forEach { file -> code.append(file.readText()).append('\n') }
        }
        code.append(File(plugin.dir, plugin.entry).readText())
        return code.toString()
    }

    /**
     * Collect ES modules with their own function scope so top-level identifiers (e.g. `SBOX` in QQ's
     * source.js and lib/03_ag1.js) do not collide like flat concatenation did.
     */
    private fun collectModule(
        root: File,
        rel: String,
        out: LinkedHashMap<String, Pair<String, List<String>>>,
    ) {
        if (out.containsKey(rel)) return
        val file = File(root, rel)
        if (!file.isFile) return
        val pair = transformModuleSource(file.readText(), rel, root)
        out[rel] = pair
        for (depRel in pair.second) collectModule(root, depRel, out)
    }

    private fun relativeModulePath(root: File, file: File): String {
        val raw = runCatching {
            file.canonicalFile.relativeTo(root.canonicalFile).invariantSeparatorsPath
        }.getOrDefault(file.name)
        return normalizeJsPath(raw)
    }

    private fun resolveModuleSpec(fromRel: String, spec: String, root: File): String? {
        val baseDir = fromRel.substringBeforeLast('/', "")
        val joined = if (spec.startsWith("./") || spec.startsWith("../")) {
            (if (baseDir.isEmpty()) "" else "$baseDir/") + spec
        } else spec
        val norm = normalizeJsPath(joined)
        val withJs = if (norm.endsWith(".js")) norm else "$norm.js"
        if (File(root, withJs).isFile) return withJs
        if (File(root, norm).isFile) return norm
        return null
    }

    private fun normalizeJsPath(raw: String): String {
        val out = ArrayList<String>()
        for (part in raw.replace('\\', '/').split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (out.isNotEmpty()) out.removeAt(out.lastIndex)
                else -> out += part
            }
        }
        return out.joinToString("/")
    }

    private fun transformModuleSource(source: String, rel: String, root: File): Pair<String, List<String>> {
        val normalizedSource = MULTILINE_IMPORT.replace(source) { match ->
            match.value.replace(Regex("""\s+"""), " ")
        }
        val body = StringBuilder(normalizedSource.length + 512)
        val deps = LinkedHashSet<String>()
        val exported = LinkedHashSet<String>()
        for (line in normalizedSource.lineSequence()) {
            val trimmed = line.trimStart()
            if (trimmed.startsWith("import ")) {
                val fromMatch = IMPORT_FROM_FULL.matchEntire(trimmed)
                if (fromMatch != null) {
                    val clause = fromMatch.groupValues[1].trim()
                    val spec = fromMatch.groupValues[2]
                    val target = resolveModuleSpec(rel, spec, root)
                    if (target != null) {
                        deps += target
                        body.append(transformImportClause(clause, target)).append('\n')
                    }
                    continue
                }
                val bareMatch = IMPORT_BARE_FULL.matchEntire(trimmed)
                if (bareMatch != null) {
                    val target = resolveModuleSpec(rel, bareMatch.groupValues[1], root)
                    if (target != null) {
                        deps += target
                        body.append("__req(").append(jsString(target)).append(");\n")
                    }
                    continue
                }
            }
            val exportDecl = MODULE_EXPORT_DECL.find(line)
            if (exportDecl != null) {
                val name = exportDecl.groupValues[3]
                exported += name
                body.append(line.replaceFirst(EXPORT_PREFIX_ONLY, "${exportDecl.groupValues[1]}")).append('\n')
                continue
            }
            if (trimmed.startsWith("export default ")) {
                body.append(line.replaceFirst(EXPORT_DEFAULT_ONLY, "module.exports.default = ")).append('\n')
                continue
            }
            body.append(line).append('\n')
        }
        val indent = "  "
        for (name in exported) body.append(indent).append("module.exports.").append(name).append(" = ").append(name).append(";\n")
        return body.toString() to deps.toList()
    }

    private fun transformImportClause(clauseRaw: String, targetRel: String): String {
        val targetExpr = "__req(${jsString(targetRel)})"
        val clause = clauseRaw.trim().removeSuffix(",").trim()
        val braceStart = clause.indexOf('{')
        if (braceStart >= 0) {
            val braceEnd = clause.lastIndexOf('}').takeIf { it > braceStart } ?: clause.length
            val inner = clause.substring(braceStart + 1, braceEnd)
            val props = ArrayList<String>()
            for (part in inner.split(',')) {
                val t = part.trim()
                if (t.isEmpty()) continue
                val asIdx = t.indexOf(" as ")
                if (asIdx > 0) {
                    val orig = t.substring(0, asIdx).trim()
                    val alias = t.substring(asIdx + 4).trim()
                    props += "$orig: $alias"
                } else {
                    props += t
                }
            }
            val head = clause.substring(0, braceStart).trim().removeSuffix(",").trim()
            val destructure = "{ " + props.joinToString(", ") + " }"
            return if (head.isNotEmpty()) {
                "var __imp=${targetExpr};const ${jsValidIdent(head)}=${targetExpr};const $destructure=__imp;"
            } else {
                "const $destructure=$targetExpr;"
            }
        }
        val star = Regex("""^\*\s+as\s+([A-Za-z_$][\w$]*)$""").matchEntire(clause)
        if (star != null) return "const ${star.groupValues[1]}=$targetExpr;"
        val local = jsValidIdent(clause)
        return "var __m=$targetExpr;const $local=(__m!=null&&__m.default!==undefined)?__m.default:__m;"
    }

    private fun jsValidIdent(raw: String): String {
        val s = raw.trim()
        return if (Regex("""^[A-Za-z_$][\w$]*$""").matches(s)) s else "__imported"
    }

    private suspend fun call(pluginId: String, method: String, request: JSONObject): String? {
        val script = buildString {
            append("(function(){var p=(window.__lyrico||{})[").append(jsString(pluginId)).append("];")
            append("if(!p||typeof p[").append(jsString(method)).append("]!=='function')return null;")
            append("return p[").append(jsString(method)).append("](").append(request.toString()).append(");})()")
        }
        return eval(script)
    }

    private fun jsonArray(raw: String): JSONArray? {
        val value = runCatching { JSONTokener(raw).nextValue() }.getOrNull() ?: return null
        return when (value) {
            is JSONArray -> value
            is String -> runCatching { JSONArray(value) }.getOrNull()
            else -> null
        }
    }

    private fun jsonArrayOrWrap(raw: String?): JSONArray? {
        if (raw.isNullOrBlank()) return null
        val value = runCatching { JSONTokener(raw).nextValue() }.getOrNull() ?: return null
        return when (value) {
            is JSONArray -> value
            is JSONObject -> JSONArray().put(value)
            is String -> jsonArrayOrWrap(value)
            else -> null
        }
    }

    class HostBridge {
        @JavascriptInterface
        fun resolve(callId: String, json: String?) {
            pending.remove(callId)?.let { deferred ->
                val _ = runCatching { if (deferred.isActive) deferred.complete(json) }
            }
        }

        @JavascriptInterface
        fun appPackageName(): String = MelodyApp.instance.packageName

        @JavascriptInterface
        fun appVersion(): String = runCatching {
            val context = MelodyApp.instance
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }.getOrDefault("")

        @JavascriptInterface
        fun userAgent(): String = UA

        @JavascriptInterface
        fun runtimeInfo(): String = runtimeInfoJson

        @JavascriptInterface
        fun md5(text: String): String = hexOf(
            MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8)),
        )

        @JavascriptInterface
        fun aesEncrypt(text: String, key: String, hex: Boolean): String = runCatching {
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"))
            val encrypted = cipher.doFinal(text.toByteArray(Charsets.UTF_8))
            if (hex) hexOf(encrypted) else Base64.encodeToString(encrypted, Base64.NO_WRAP)
        }.getOrDefault("")

        @JavascriptInterface
        fun aesDecrypt(base64: String, key: String): String = runCatching {
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"))
            val decrypted = cipher.doFinal(Base64.decode(base64, Base64.DEFAULT))
            String(decrypted, Charsets.UTF_8)
        }.getOrDefault("")

        @JavascriptInterface
        fun inflate(base64: String): String = runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            inflateText(bytes) ?: ""
        }.getOrDefault("")

        @JavascriptInterface
        fun request(payload: String): String {
            val json = runCatching { JSONObject(payload) }.getOrNull()
                ?: return failure(-1, "bad request")
            val url = json.optString("url").trim()
            if (url.isBlank()) return failure(-1, "empty url")
            val method = json.optString("method").ifBlank { "GET" }.uppercase()
            val binary = json.optBoolean("binary", false)
            val headers = json.optJSONObject("headers")
            val body = json.optString("body")
            val bodyBase64 = json.optString("bodyBase64")
            val connectMs = json.optInt("connectTimeoutMs", 0).takeIf { it > 0 } ?: DEFAULT_CONNECT_MS
            val readMs = json.optInt("readTimeoutMs", 0).takeIf { it > 0 } ?: DEFAULT_READ_MS
            val builder = Request.Builder().url(url)
            var declaredType = ""
            val names = headers?.names()
            if (names != null) {
                for (index in 0 until names.length()) {
                    val name = names.optString(index)
                    val value = headers.optString(name)
                    if (name.equals("Accept-Encoding", true)) continue
                    if (name.equals("Content-Length", true)) continue
                    if (name.equals("Content-Type", true)) {
                        declaredType = value
                        continue
                    }
                    builder.header(name, value)
                }
            }
            val mediaType = mediaTypeOf(json.optString("contentType").ifBlank { declaredType })
                ?: defaultMediaType(body, bodyBase64.isNotBlank())
            val requestBody = if (method == "GET" || method == "HEAD") {
                null
            } else {
                val data = if (bodyBase64.isNotBlank()) {
                    Base64.decode(bodyBase64, Base64.DEFAULT)
                } else {
                    body.toByteArray(Charsets.UTF_8)
                }
                okhttp3.RequestBody.create(mediaType, data)
            }
            return runCatching {
                builder.method(method, requestBody)
                HttpClient.clientFor(connectMs, readMs, readMs)
                    .newCall(builder.build())
                    .execute()
                    .use { response ->
                        val result = JSONObject()
                            .put("code", response.code())
                            .put("message", response.message())
                            .put("headers", headerJson(response))
                        val bytes = response.body()?.bytes() ?: ByteArray(0)
                        if (binary) {
                            result.put("body", "")
                            result.put("bodyBase64", Base64.encodeToString(bytes, Base64.NO_WRAP))
                        } else {
                            result.put("body", decodeBody(bytes, response.header("Content-Type")))
                            result.put("bodyBase64", "")
                        }
                        result.toString()
                    }
            }.getOrElse { failure(-1, it.message.orEmpty()) }
        }
    }

    private fun failure(code: Int, message: String): String = JSONObject()
        .put("code", code)
        .put("message", message)
        .put("headers", JSONObject())
        .put("body", "")
        .put("bodyBase64", "")
        .toString()

    private fun headerJson(response: okhttp3.Response): JSONObject {
        val headers = JSONObject()
        val source = response.headers()
        source.names().forEach { name ->
            val values = source.values(name)
            if (values.size > 1) {
                headers.put(name.lowercase(), JSONArray(values))
            } else {
                headers.put(name.lowercase(), values.firstOrNull().orEmpty())
            }
        }
        return headers
    }

    private fun mediaTypeOf(raw: String): MediaType? =
        raw.takeIf { it.isNotBlank() }?.let { runCatching { MediaType.parse(it) }.getOrNull() }

    private fun defaultMediaType(body: String, binary: Boolean): MediaType? {
        if (binary) return MediaType.parse("application/octet-stream")
        val text = body.trimStart()
        if (text.startsWith("{") || text.startsWith("[")) {
            return MediaType.parse("application/json; charset=utf-8")
        }
        if (text.contains('=')) return MediaType.parse("application/x-www-form-urlencoded; charset=utf-8")
        return null
    }

    private fun decodeBody(bytes: ByteArray, contentType: String?): String {
        val charset = CHARSET_PATTERN.find(contentType.orEmpty())
            ?.groupValues?.getOrNull(1)?.trim('"', ' ', ';')
            ?.takeIf { it.isNotBlank() }
            ?.let { name -> runCatching { java.nio.charset.Charset.forName(name) }.getOrNull() }
            ?: Charsets.UTF_8
        return runCatching { String(bytes, charset) }.getOrDefault("")
    }

    private fun inflateText(bytes: ByteArray): String? {
        inflateWith(bytes, false)?.let { return it }
        return inflateWith(bytes, true)
    }

    private fun inflateWith(bytes: ByteArray, nowrap: Boolean): String? {
        val inflater = Inflater(nowrap)
        inflater.setInput(bytes)
        val out = ByteArrayOutputStream(bytes.size.coerceAtLeast(1024) * 2)
        val buffer = ByteArray(16 * 1024)
        return try {
            while (!inflater.finished()) {
                val read = inflater.inflate(buffer)
                if (read > 0) {
                    out.write(buffer, 0, read)
                    continue
                }
                if (inflater.needsDictionary()) return null
                if (inflater.needsInput()) break
            }
            if (out.size() == 0) null else String(out.toByteArray(), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun hexOf(bytes: ByteArray): String = buildString {
        bytes.forEach { byte -> append(((byte.toInt() and 0xff) + 0x100).toString(16).substring(1)) }
    }

    private val MULTILINE_IMPORT = Regex("""import\s+\{[^}]*\}\s+from\s*["'][^"']+["']\s*;?""")
    private val LRC_LINE_TAG = Regex("""\[\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?]""")
    private val WORD_TIME_TAG = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")
    private val IMPORT_FROM_FULL = Regex("""^import\s+(.+?)\s+from\s*["']([^"']+)["']\s*;?\s*$""")
    private val IMPORT_BARE_FULL = Regex("""^import\s*["']([^"']+)["']\s*;?\s*$""")
    private val MODULE_EXPORT_DECL = Regex("""^(\s*)export\s+((?:async\s+)?(?:function|const|let|var|class)\s+)([A-Za-z_$][\w$]*)""")
    private val EXPORT_PREFIX_ONLY = Regex("""^(\s*)export\s+""")
    private val EXPORT_DEFAULT_ONLY = Regex("""^(\s*)export\s+default\s+""")
    private val MODULE_LOADER_RUNTIME = """
var __cache={};
function __norm(p){var parts=p.split('/'),out=[];for(var i=0;i<parts.length;i++){var s=parts[i];if(!s||s==='.')continue;if(s==='..'){if(out.length)out.pop();}else{out.push(s);}}return out.join('/');}
function __rel(from,req){var r=String(req||'');if(r.indexOf('./')===0||r.indexOf('../')===0){var b=from.indexOf('/')>=0?from.slice(0,from.lastIndexOf('/')):'';r=(b?b+'/':'')+r;}r=__norm(r);if(r.slice(-3)!=='.js')r+='.js';return r;}
function __loadKey(key){key=__rel('',key);if(__cache[key])return __cache[key].exports;var fn=__mods[key];if(!fn)throw new Error('module missing: '+key);var m={exports:{}};__cache[key]=m;fn(m,m.exports,function(r){return __loadKey(__rel(key,r));},__p);return m.exports;}
""".trimIndent()
    private val CHARSET_PATTERN = Regex("""charset=([^;\s]+)""", RegexOption.IGNORE_CASE)
}
