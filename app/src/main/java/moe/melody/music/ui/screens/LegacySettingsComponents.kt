package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.music.AudioQuality
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.PlaybackController

/** Plain COUI Card container accepting ordinary ColumnScope rows (non-CardListGroup callers). */
@Composable
internal fun SettingsSection(
    title: String? = null,
    footnote: String? = null,
    titleTrailing: (@Composable (() -> Unit))? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (title != null) {
            SmallTitle(
                text = title,
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            )
        }
        titleTrailing?.invoke()
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
        if (footnote != null) {
            Text(
                text = footnote,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                color = COUITheme.colorScheme.labelSecondaryVariant,
                style = COUITheme.textStyles.bodyS,
            )
        }
    }
}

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
                            MusicLibrary.setDownloadQuality(quality)
                        } else {
                            MusicLibrary.setQuality(quality)
                            PlaybackController.reloadCurrent()
                        }
                    },
                )
            },
        )
    }
}
