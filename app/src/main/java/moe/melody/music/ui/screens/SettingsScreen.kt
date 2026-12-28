package moe.melody.music.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.AudioQuality
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.PlaybackController
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.rememberPopupBackdrop
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.basic.OverlayDropdownMenu
import moe.melody.music.ui.theme.rememberDynamicColorEnabled
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import moe.melody.music.ui.coui.MiuixTheme
import moe.melody.music.ui.coui.overScrollVertical
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.CloudFill
import io.github.suqi8.coui.kmp.icon.extended.Backup
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Notes
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.icon.extended.Image
import io.github.suqi8.coui.kmp.icon.extended.FolderFill
import io.github.suqi8.coui.kmp.icon.extended.Recording
import io.github.suqi8.coui.kmp.icon.extended.Music
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.icon.extended.Home
import io.github.suqi8.coui.kmp.icon.extended.Phone
import androidx.compose.ui.graphics.vector.ImageVector
import moe.melody.music.ui.coui.overscrollOffset

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    bottomInset: Dp? = null,
    contentStartInset: Dp = 0.dp,
    contentEndInset: Dp = 0.dp,
    scrollBehavior: ScrollBehavior? = null,
    onOpenWallpaper: () -> Unit = {},
    onOpenPlayerSettings: () -> Unit = {},
    onOpenPlayInterfaceSettings: () -> Unit = {},
    onOpenLyricsSettings: () -> Unit = {},
    onOpenPlaybackSettings: () -> Unit = {},
    onOpenSourceSettings: () -> Unit = {},
    onOpenDownloadSettings: () -> Unit = {},
    onOpenDataSettings: () -> Unit = {},
    onOpenLabSettings: () -> Unit = {},
    onOpenScanMusic: () -> Unit = {},
    onOpenCloudServerSettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenCheckUpdate: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val musicSettings by MusicLibrary.settings.collectAsState()

    val dropdownBackdrop = rememberPopupBackdrop().takeIf { LocalAdvancedMaterialEnabled.current }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .overScrollVertical(onOffsetChanged = { scrollBehavior?.state?.overscrollOffset = it })
            .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
            .then(
                scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
            ),
        contentPadding = PaddingValues(
            start = 12.dp + contentStartInset,
            end = 12.dp + contentEndInset,
            top = topInset + 16.dp,
            bottom = bottomInset ?: secondaryBottomInset()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsSection {
                ArrowPreference(
                    title = "播放与音频",
                    startAction = { SettingsBadge(SettingsBadgeBlue, COUIIcons.Settings) },
                    onClick = onOpenPlaybackSettings,
                )
                ArrowPreference(
                    title = "在线音源",
                    startAction = { SettingsBadge(SettingsBadgeRed, COUIIcons.Music) },
                    onClick = onOpenSourceSettings,
                )
                SwitchPreference(
                    title = "电台模式",
                    summary = "在首页显示电台入口",
                    startAction = { SettingsBadge(SettingsBadgePurple, COUIIcons.Recording) },
                    checked = musicSettings.radioModeEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        MusicLibrary.setRadioModeEnabled(it)
                    },
                )
            }
        }
        item {
            SettingsSection {
                val homeTab = MusicLibrary.defaultHomeTab.collectAsState().value
                OverlayDropdownMenu(
                    title = "默认主页",
                    entry = remember(homeTab) {
                        DropdownEntry(
                            items = listOf(
                                DropdownItem(
                                    text = "首页",
                                    selected = homeTab == 0,
                                    onClick = { MusicLibrary.setDefaultHomeTab(0) },
                                ),
                                DropdownItem(
                                    text = "曲库",
                                    selected = homeTab == 1,
                                    onClick = { MusicLibrary.setDefaultHomeTab(1) },
                                ),
                                DropdownItem(
                                    text = "记录",
                                    selected = homeTab == 2,
                                    onClick = { MusicLibrary.setDefaultHomeTab(2) },
                                ),
                                DropdownItem(text = "设置", selected = homeTab == 3,
                                    onClick = { MusicLibrary.setDefaultHomeTab(3) }),
                            ),
                        )
                    },
                    backdrop = dropdownBackdrop,
                    startAction = { SettingsBadge(SettingsBadgeYellow, COUIIcons.Home) },
                )
                ArrowPreference(
                    title = "更换壁纸",
                    startAction = { SettingsBadge(SettingsBadgePink, COUIIcons.Image) },
                    onClick = onOpenWallpaper,
                )
                ArrowPreference(
                    title = "主题风格",
                    startAction = { InterfaceSettingsBadge() },
                    onClick = onOpenPlayerSettings,
                )
                ArrowPreference(
                    title = "界面交互",
                    startAction = { SettingsBadge(SettingsBadgeGreen, COUIIcons.Phone) },
                    onClick = onOpenPlayInterfaceSettings,
                )
                ArrowPreference(
                    title = "歌词设置",
                    startAction = { SettingsBadge(SettingsBadgeRed, COUIIcons.Notes) },
                    onClick = onOpenLyricsSettings,
                )
            }
        }
        item {
            SettingsSection {
                ArrowPreference(
                    title = "下载设置",
                    startAction = { SettingsBadge(SettingsBadgeGreen, COUIIcons.Download) },
                    onClick = onOpenDownloadSettings,
                )
                ArrowPreference(
                    title = "本地曲库",
                    startAction = { SettingsBadge(SettingsBadgeOrange, COUIIcons.FolderFill) },
                    onClick = onOpenScanMusic,
                )
                ArrowPreference(
                    title = "云端服务器",
                    startAction = { SettingsBadge(SettingsBadgeYellow, COUIIcons.CloudFill) },
                    onClick = onOpenCloudServerSettings,
                )
                ArrowPreference(
                    title = "数据管理",
                    startAction = { SettingsBadge(SettingsBadgeBlue, COUIIcons.Backup) },
                    onClick = onOpenDataSettings,
                )
            }
        }
        item {
            SettingsSection {
                ArrowPreference(
                    title = "实验室",
                    startAction = { SettingsBadge(SettingsBadgeOrange, COUIIcons.Import) },
                    onClick = onOpenLabSettings,
                )
            }
        }
        item {
            SettingsSection {
                ArrowPreference(
                    title = "关于应用",
                    startAction = { SettingsBadge(SettingsBadgeGray, COUIIcons.Phone) },
                    onClick = onOpenAbout,
                )
                ArrowPreference(
                    title = "检查更新",
                    startAction = { SettingsBadge(SettingsBadgePurple, COUIIcons.Import) },
                    onClick = onOpenCheckUpdate,
                )
            }
        }
    }
}

@Composable
private fun SettingsBadge(badgeColor: Color, symbol: ImageVector) {
    val icon = remember(symbol) { symbol }
    val dynamicColor = rememberDynamicColorEnabled()

    val fill = if (dynamicColor) MiuixTheme.colorScheme.primary else badgeColor
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(SettingsBadgeSize)
                .clip(RoundedCornerShape(SettingsBadgeCorner))
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = rememberVectorPainter(icon),
                contentDescription = null,
                modifier = Modifier.size(SettingsBadgeGlyphSize),
                colorFilter = ColorFilter.tint(SettingsBadgeGlyphColor),
            )
        }
        Spacer(Modifier.width(SettingsBadgeTextGap - 8.dp))
    }
}

@Composable
private fun InterfaceSettingsBadge() {
    SettingsBadge(SettingsBadgePurple, COUIIcons.Settings)
}

private val SettingsBadgeSize = 28.dp
private val SettingsBadgeCorner = 7.5.dp
private val SettingsBadgeGlyphSize = 22.4.dp
private val SettingsBadgeBlue = Color(0xFF4980F7)
private val SettingsBadgeRed = Color(0xFFE74B3C)
private val SettingsBadgeGreen = Color(0xFF61CB51)
private val SettingsBadgeYellow = Color(0xFFF5BF45)
private val SettingsBadgeOrange = Color(0xFFED722E)
private val SettingsBadgeGray = Color(0xFF8F9CAD)
private val SettingsBadgePurple = Color(0xFF7468F0)
private val SettingsBadgePink = Color(0xFFED678A)
private val SettingsBadgeGlyphColor = Color.White
private val SettingsBadgeTextGap = 16.dp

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
                content = content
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
                color = MiuixTheme.colorScheme.labelPrimaryVariant.copy(alpha = 0.7f),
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
                    }
                )
            }
        )
    }
}
