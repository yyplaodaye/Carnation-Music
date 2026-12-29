package moe.melody.music.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import moe.melody.music.music.MusicFreeRuntime
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.components.GlassDialog
import moe.melody.music.ui.components.LoadingDialog
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val HebiPluginsJsonUrl = "https://hebijunge.github.io/musicfree-plugins/plugins.json"
private const val GhRawPrefix = "https://raw.githubusercontent.com/"
private const val GhProxyPrefix = "https://gh-proxy.org/"
private const val CatalogItemTimeoutMs = 60_000L
private const val CatalogTotalBudgetMs = 180_000L

@Composable
internal fun BuiltInSourceCatalogDialog(
    show: Boolean,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toast: (String) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }

    var tabIndex by rememberSaveable { mutableStateOf(0) }
    var hebiItems by remember { mutableStateOf(BuiltInHebiItems) }
    var selectedUrls by remember { mutableStateOf(emptySet<String>()) }
    var importing by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            // Refresh MusicFree plugin index in background; embedded snapshot serves offline / first paint.
            launch {
                val body = withTimeoutOrNull(20_000L) {
                    MusicFreeRuntime.fetchScript(HebiPluginsJsonUrl)
                } ?: return@launch
                val fresh = withContext(Dispatchers.IO) { parseHebiPluginsJson(body) }
                if (!fresh.isNullOrEmpty()) hebiItems = fresh
            }
        } else {
            importing = false
        }
    }

    val sites = listOf(
        Triple("LX Music", BuiltInLxItems, "洛雪音源（单链接导入，自动加速）"),
        Triple("MF 插件集", hebiItems, "hebijunge 维护的 MusicFree 插件索引"),
        Triple("iMWZH", BuiltInImwzhItems, "imwzh.com 收录的聚合仓库与单插件"),
    )
    val current = sites[tabIndex]
    val allSelectedItems = remember(selectedUrls, hebiItems) {
        (BuiltInLxItems + hebiItems + BuiltInImwzhItems).distinctBy { it.url }.filter { it.url in selectedUrls }
    }
    val currentUrls = current.second.map { it.url }.toSet()
    val allCurrentSelected = currentUrls.isNotEmpty() && currentUrls.all { it in selectedUrls }
    val listMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.25f).dp.coerceIn(110.dp, 250.dp)

    fun toggleUrl(url: String) {
        if (importing) return
        selectedUrls = if (url in selectedUrls) selectedUrls - url else selectedUrls + url
    }

    fun startImport() {
        if (importing || allSelectedItems.isEmpty()) return
        val targets = allSelectedItems
        scope.launch {
            importing = true
            val tally = ImportTally()
            try {
                val deadline = System.currentTimeMillis() + CatalogTotalBudgetMs
                for (item in targets) {
                    if (System.currentTimeMillis() >= deadline) {
                        tally.fail()
                        continue
                    }
                    val ok = runCatching {
                        importCatalogItem(item, tally)
                    }.getOrElse {
                        if (it is kotlinx.coroutines.CancellationException) throw it
                        false
                    }
                    if (!ok) tally.fail()
                }
                if (tally.installed > 0) {
                    StreamApi.invalidateAutoOrder()
                    MusicFreeRuntime.reloadAll()
                    toast("已导入 ${tally.installed} 个音源" + if (tally.failed > 0) "，${tally.failed} 个失败" else "")
                    onDismiss()
                } else {
                    toast("未能导入所选音源，请检查网络后重试")
                }
            } finally {
                importing = false
            }
        }
    }

    GlassDialog(
        show = show,
        onDismissRequest = { if (!importing) onDismiss() },
        backdrop = backdrop,
        material = glassSurfaceMaterial(),
        title = "内置音源库",
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            GlassTabRow(
                tabs = sites.map { it.first },
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
                colors = GlassTabRowDefaults.primaryColors(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "共 ${current.second.size} 项 · 已选 ${selectedUrls.size} 项",
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (allCurrentSelected) "清空" else "全选本页",
                    fontSize = 13.sp,
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !importing) {
                            selectedUrls = if (allCurrentSelected) selectedUrls - currentUrls else selectedUrls + currentUrls
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = "可跨站勾选一次导入；${current.third}",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = listMaxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                current.second.forEach { item ->
                    val checked = item.url in selectedUrls
                    Surface(
                        onClick = { toggleUrl(item.url) },
                        enabled = !importing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) scheme.primary.copy(alpha = 0.16f) else scheme.secondaryContainer,
                        contentColor = scheme.onSurface,
                        shadowElevation = 0.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                state = if (checked) ToggleableState.On else ToggleableState.Off,
                                onClick = { toggleUrl(item.url) },
                                modifier = Modifier.size(32.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.kind,
                                        fontSize = 11.sp,
                                        color = if (item.kind == "单插件") scheme.onSurfaceVariantSummary else scheme.primary,
                                    )
                                }
                                val sub = buildList {
                                    if (item.version.isNotBlank()) add(if (item.version.startsWith("v")) item.version else "v${item.version}")
                                    if (item.summary.isNotBlank()) add(item.summary)
                                }.joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = { if (!importing) onDismiss() },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                TextButton(
                    text = if (importing) "导入中…" else "导入选中 (${allSelectedItems.size})",
                    onClick = { startImport() },
                    modifier = Modifier.weight(1.2f),
                    enabled = allSelectedItems.isNotEmpty() && !importing,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
        LoadingDialog(show = importing, text = "正在从内置音源站导入……")
    }
}

private fun parseHebiPluginsJson(body: String): List<BuiltInSourceItem>? {
    val root = runCatching { org.json.JSONObject(body.trim()) }.getOrNull() ?: return null
    val arr = root.optJSONArray("plugins") ?: return null
    val out = ArrayList<BuiltInSourceItem>()
    val seen = HashSet<String>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val url = obj.optString("url").ifBlank { obj.optString("srcUrl") }.trim()
        if (url.isBlank() || !seen.add(url)) continue
        out.add(
            BuiltInSourceItem(
                name = obj.optString("name").trim().ifBlank { "MusicFree 插件" },
                version = obj.optString("version").trim(),
                summary = "MusicFree 插件",
                url = url,
                kind = "单插件",
            )
        )
    }
    return out.ifEmpty { null }
}

private suspend fun importCatalogItem(item: BuiltInSourceItem, tally: ImportTally): Boolean {
    val candidates = if (item.url.startsWith(GhRawPrefix)) {
        listOf(GhProxyPrefix + item.url, item.url)
    } else {
        listOf(item.url)
    }
    for (candidate in candidates) {
        val body = withTimeoutOrNull(30_000L) { MusicFreeRuntime.fetchScript(candidate) }
        if (body.isNullOrBlank() || body.trimStart().startsWith("<")) continue
        val ok = withTimeoutOrNull(CatalogItemTimeoutMs) {
            withContext(Dispatchers.IO) {
                if (item.kind == "聚合仓库") {
                    parseAndInstallRepository(body, candidate, tally, fallbackName = item.name)
                } else {
                    installSingleCatalogScript(body, candidate, item, tally)
                }
            }
        } == true
        if (ok) return true
    }
    return false
}

private suspend fun installSingleCatalogScript(
    text: String,
    srcUrl: String,
    item: BuiltInSourceItem,
    tally: ImportTally,
): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("<")) return false
    val probed = MusicFreeRuntime.probeMeta(trimmed)
    val base = probed ?: MusicFreeRuntime.parseMeta(trimmed)
        ?: moe.melody.music.music.MusicFreePluginStore.Meta(
            name = item.name, version = item.version, author = "", srcUrl = srcUrl,
        )
    val displayName = if (item.kind == "单插件") item.name.ifBlank { base.name } else base.name.ifBlank { item.name }
    val finalName = displayName.ifBlank { "自定义音源" }
    val finalVersion = item.version.ifBlank { base.version }
    val meta = base.copy(name = finalName, version = finalVersion, srcUrl = srcUrl)
    return if (moe.melody.music.music.MusicFreePluginStore.install(
            "repo_plugin", trimmed, srcUrl, finalName, meta, seed = srcUrl,
        ) != null
    ) {
        tally.pass()
        true
    } else {
        false
    }
}
