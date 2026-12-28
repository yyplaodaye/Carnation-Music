package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.AudioQuality
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.PlaybackController
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Legacy Miuix group container kept for settings pages that have not been migrated to COUI yet.
@Composable
internal fun SettingsSection(
    title: String? = null,
    footnote: String? = null,
    titleTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (title != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallTitle(
                    text = title,
                    modifier = Modifier
                        .weight(1f)
                        .offset(x = (-12).dp),
                )
                titleTrailing?.invoke()
            }
        }
        Card(
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth().cardGlass(RoundedCornerShape(20.dp)),
            insideMargin = PaddingValues(0.dp),
            colors = cardGlassColors(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
        if (footnote != null) {
            Text(
                text = footnote,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary.copy(alpha = 0.7f),
            )
        }
    }
}

// Legacy Miuix dropdown model used by PlaybackSettingsSheet (still Miuix).
@Composable
internal fun qualityDropdownEntry(
    musicSettings: MusicSettings,
    isDownload: Boolean,
): DropdownEntry {
    val haptic = LocalHapticFeedback.current
    val selected = if (isDownload) musicSettings.downloadQuality else musicSettings.quality
    return remember(selected, isDownload) {
        DropdownEntry(
            items = AudioQuality.entries.map { quality ->
                DropdownItem(
                    text = quality.label,
                    summary = quality.bitrateText,
                    selected = selected == quality,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        if (isDownload) {
                            moe.melody.music.music.MusicLibrary.setDownloadQuality(quality)
                        } else {
                            moe.melody.music.music.MusicLibrary.setQuality(quality)
                            PlaybackController.reloadCurrent()
                        }
                    },
                )
            },
        )
    }
}
