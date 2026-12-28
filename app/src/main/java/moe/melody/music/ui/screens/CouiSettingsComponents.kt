package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.CardListGroupScope
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.preference.WindowDropdownPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.music.AudioQuality
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.PlaybackController

/**
 * Native COUI card-list section. Each row must be declared with `item { ... }` so COUI can apply
 * head/middle/tail metrics and draw its own dividers (never add manual HorizontalDividers here).
 */
@Composable
internal fun CouiSettingsSection(
    title: String? = null,
    footnote: String? = null,
    titleTrailing: (@Composable () -> Unit)? = null,
    content: CardListGroupScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (title != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallTitle(
                    text = title,
                    modifier = Modifier.weight(1f),
                    insideMargin = PaddingValues(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                )
                titleTrailing?.invoke()
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(),
        ) {
            CardListGroup(content = content)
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

/**
 * COUI dropdown rendered in a platform window so it works inside the current Miuix DetailPage /
 * main-shell containers without requiring a COUI Scaffold ancestor.
 */
@Composable
internal fun CouiDropdownMenu(
    entry: DropdownEntry,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    startAction: @Composable (() -> Unit)? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    WindowDropdownPreference(
        entry = entry,
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        startAction = startAction,
        onExpandedChange = onExpandedChange,
    )
}

@Composable
internal fun couiQualityDropdownEntry(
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
