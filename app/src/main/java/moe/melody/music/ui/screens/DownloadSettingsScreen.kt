package moe.melody.music.ui.screens

import android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
import android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.SystemDirectoryPicker
import moe.melody.music.music.displayPathOfTreeUri
import io.github.suqi8.coui.kmp.blur.LayerBackdrop

@Composable
fun DownloadSettingsScreen(
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val settings by MusicLibrary.settings.collectAsState()

    val folderLauncher = rememberLauncherForActivityResult(SystemDirectoryPicker()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val _ = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                FLAG_GRANT_READ_URI_PERMISSION or FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val display = displayPathOfTreeUri(uri)?.let { if (it.endsWith('/')) it else "$it/" }
            ?: MusicSettings.DEFAULT_DOWNLOAD_PATH
        MusicLibrary.setDownloadPath(display, uri.toString())
    }

    DetailPage(
        title = "下载设置",
        onBack = onBack,
        backdrop = backdrop,
        listModifier = Modifier.background(COUITheme.colorScheme.backgroundWithCard),
        header = {},
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CouiSettingsSection {
                    item {
                        ArrowPreference(
                            title = "下载位置",
                            summary = settings.downloadPath,
                            onClick = { folderLauncher.launch(Unit) },
                        )
                    }
                    item {
                        CouiDropdownMenu(
                            title = "下载音质",
                            summary = "实际音质以音源为准",
                            entry = couiQualityDropdownEntry(settings, isDownload = true),
                        )
                    }
                    item {
                        val nameEntry = remember(settings.downloadNamePattern) {
                            DropdownEntry(
                                items = MusicSettings.DOWNLOAD_NAME_PATTERNS.mapIndexed { index, pattern ->
                                    DropdownItem(
                                        text = MusicSettings.DOWNLOAD_NAME_PATTERN_LABELS[index],
                                        selected = settings.downloadNamePattern == pattern,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            MusicLibrary.setDownloadNamePattern(pattern)
                                        },
                                    )
                                },
                            )
                        }
                        CouiDropdownMenu(
                            title = "下载文件名称",
                            entry = nameEntry,
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "下载时写入元数据",
                            checked = settings.downloadMetadata,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setDownloadMetadata(it)
                            },
                        )
                    }
                }
            }
        }
    }
}
