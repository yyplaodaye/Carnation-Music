package moe.melody.music.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Background
import io.github.suqi8.coui.kmp.icon.extended.Backup
import io.github.suqi8.coui.kmp.icon.extended.CloudFill
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.FolderFill
import io.github.suqi8.coui.kmp.icon.extended.Home
import io.github.suqi8.coui.kmp.icon.extended.MindMap
import io.github.suqi8.coui.kmp.icon.extended.Music
import io.github.suqi8.coui.kmp.icon.extended.Notes
import io.github.suqi8.coui.kmp.icon.extended.Phone
import io.github.suqi8.coui.kmp.icon.extended.Recording
import io.github.suqi8.coui.kmp.icon.extended.Theme
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.icon.extended.VolumeUp
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import moe.melody.music.music.MusicLibrary
import moe.melody.music.ui.theme.rememberDynamicColorEnabled

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    bottomInset: Dp? = null,
    contentStartInset: Dp = 0.dp,
    contentEndInset: Dp = 0.dp,
    // Bridge only: the outer GlassTopAppBar is still Miuix until the app shell is migrated.
    scrollBehavior: io.github.suqi8.coui.kmp.basic.ScrollBehavior? = null,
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
    val homeTab by MusicLibrary.defaultHomeTab.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(COUITheme.colorScheme.backgroundWithCard)
            .overScrollVertical()
            .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
            .then(
                scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier,
            ),
        contentPadding = PaddingValues(
            start = 12.dp + contentStartInset,
            end = 12.dp + contentEndInset,
            top = topInset + 16.dp,
            bottom = bottomInset ?: secondaryBottomInset(),
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CouiSettingsSection {
                item {
                    ArrowPreference(
                        title = "播放与音频",
                        startAction = { SettingsBadge(SettingsBadgeBlue, COUIIcons.VolumeUp) },
                        onClick = onOpenPlaybackSettings,
                    )
                }
                item {
                    ArrowPreference(
                        title = "在线音源",
                        startAction = { SettingsBadge(SettingsBadgeRed, COUIIcons.Music) },
                        onClick = onOpenSourceSettings,
                    )
                }
                item {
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
        }
        item {
            CouiSettingsSection {
                item {
                    CouiDropdownMenu(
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
                                    DropdownItem(
                                        text = "设置",
                                        selected = homeTab == 3,
                                        onClick = { MusicLibrary.setDefaultHomeTab(3) },
                                    ),
                                ),
                            )
                        },
                        startAction = { SettingsBadge(SettingsBadgeYellow, COUIIcons.Home) },
                    )
                }
                item {
                    ArrowPreference(
                        title = "更换壁纸",
                        startAction = { SettingsBadge(SettingsBadgePink, COUIIcons.Background) },
                        onClick = onOpenWallpaper,
                    )
                }
                item {
                    ArrowPreference(
                        title = "主题风格",
                        startAction = { SettingsBadge(SettingsBadgePurple, COUIIcons.Theme) },
                        onClick = onOpenPlayerSettings,
                    )
                }
                item {
                    ArrowPreference(
                        title = "界面交互",
                        startAction = { SettingsBadge(SettingsBadgeGreen, COUIIcons.Phone) },
                        onClick = onOpenPlayInterfaceSettings,
                    )
                }
                item {
                    ArrowPreference(
                        title = "歌词设置",
                        startAction = { SettingsBadge(SettingsBadgeRed, COUIIcons.Notes) },
                        onClick = onOpenLyricsSettings,
                    )
                }
            }
        }
        item {
            CouiSettingsSection {
                item {
                    ArrowPreference(
                        title = "下载设置",
                        startAction = { SettingsBadge(SettingsBadgeGreen, COUIIcons.Download) },
                        onClick = onOpenDownloadSettings,
                    )
                }
                item {
                    ArrowPreference(
                        title = "本地曲库",
                        startAction = { SettingsBadge(SettingsBadgeOrange, COUIIcons.FolderFill) },
                        onClick = onOpenScanMusic,
                    )
                }
                item {
                    ArrowPreference(
                        title = "云端服务器",
                        startAction = { SettingsBadge(SettingsBadgeYellow, COUIIcons.CloudFill) },
                        onClick = onOpenCloudServerSettings,
                    )
                }
                item {
                    ArrowPreference(
                        title = "数据管理",
                        startAction = { SettingsBadge(SettingsBadgeBlue, COUIIcons.Backup) },
                        onClick = onOpenDataSettings,
                    )
                }
            }
        }
        item {
            CouiSettingsSection {
                item {
                    ArrowPreference(
                        title = "实验室",
                        startAction = { SettingsBadge(SettingsBadgeOrange, COUIIcons.MindMap) },
                        onClick = onOpenLabSettings,
                    )
                }
            }
        }
        item {
            CouiSettingsSection {
                item {
                    ArrowPreference(
                        title = "关于应用",
                        startAction = { SettingsBadge(SettingsBadgeGray, COUIIcons.Phone) },
                        onClick = onOpenAbout,
                    )
                }
                item {
                    ArrowPreference(
                        title = "检查更新",
                        startAction = { SettingsBadge(SettingsBadgePurple, COUIIcons.Update) },
                        onClick = onOpenCheckUpdate,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsBadge(badgeColor: Color, icon: ImageVector) {
    val dynamicColor = rememberDynamicColorEnabled()
    val fill = if (dynamicColor) COUITheme.colorScheme.primary else badgeColor
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = rememberVectorPainter(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(Color.White),
        )
    }
}

private val SettingsBadgeBlue = Color(0xFF4980F7)
private val SettingsBadgeRed = Color(0xFFE74B3C)
private val SettingsBadgeGreen = Color(0xFF61CB51)
private val SettingsBadgeYellow = Color(0xFFF5BF45)
private val SettingsBadgeOrange = Color(0xFFED722E)
private val SettingsBadgeGray = Color(0xFF8F9CAD)
private val SettingsBadgePurple = Color(0xFF7468F0)
private val SettingsBadgePink = Color(0xFFED678A)
