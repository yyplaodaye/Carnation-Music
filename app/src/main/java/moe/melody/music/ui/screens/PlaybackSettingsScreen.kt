package moe.melody.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SliderPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.roundToInt
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.PlaybackController
import io.github.suqi8.coui.kmp.blur.LayerBackdrop

@Composable
fun PlaybackSettingsScreen(
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onOpenEqualizer: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val musicSettings by MusicLibrary.settings.collectAsState()

    DetailPage(
        title = "播放与音频",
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
                        SliderPreference(
                            title = "应用音量调节",
                            value = musicSettings.volume,
                            onValueChange = { v ->
                                MusicLibrary.setVolume(v)
                                PlaybackController.setVolume(v)
                            },
                            valueText = "${(musicSettings.volume * 100).toInt()}%",
                            valueRange = 0f..1f,
                            steps = 0,
                        )
                    }
                }

                CouiSettingsSection(title = "音频输出") {
                    item {
                        ArrowPreference(
                            title = "均衡器",
                            onClick = onOpenEqualizer,
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "高精度输出",
                            checked = musicSettings.highPrecisionOutput,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setHighPrecisionOutput(it)
                            },
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "K歌模式",
                            checked = musicSettings.karaokeEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setKaraokeEnabled(it)
                            },
                        )
                    }
                    if (musicSettings.karaokeEnabled) {
                        item(key = "karaoke_strength") {
                            SliderPreference(
                                title = "人声消除强度",
                                value = musicSettings.karaokeStrength,
                                onValueChange = { MusicLibrary.setKaraokeStrength(it) },
                                valueText = "${(musicSettings.karaokeStrength * 100).roundToInt()}%",
                                valueRange = 0f..1f,
                                steps = 0,
                            )
                        }
                    }
                }

                CouiSettingsSection(title = "播放行为") {
                    item {
                        val speedOptions = MusicSettings.PLAYBACK_SPEEDS
                        SliderPreference(
                            title = "倍速播放",
                            value = speedOptions.indexOf(musicSettings.playbackSpeed)
                                .coerceAtLeast(0)
                                .toFloat(),
                            onValueChange = { index ->
                                val target = speedOptions[index.toInt().coerceIn(speedOptions.indices)]
                                if (target != musicSettings.playbackSpeed) {
                                    MusicLibrary.setPlaybackSpeed(target)
                                    PlaybackController.setPlaybackSpeed(target)
                                }
                            },
                            valueText = MusicSettings.PLAYBACK_SPEED_LABELS[
                                speedOptions.indexOf(musicSettings.playbackSpeed).coerceAtLeast(0)
                            ],
                            valueRange = 0f..speedOptions.lastIndex.toFloat(),
                            steps = (speedOptions.size - 2).coerceAtLeast(0),
                            keyPoints = speedOptions.indices.map { it.toFloat() },
                            showKeyPoints = true,
                        )
                    }
                    item {
                        CouiDropdownMenu(
                            title = "播放音质",
                            summary = "实际音质以音源为准",
                            entry = couiQualityDropdownEntry(musicSettings, isDownload = false),
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "原生切换机制",
                            summary = "歌曲播放超过3秒时，点击上一首将从头播放该歌曲，否则切换到上一首",
                            checked = musicSettings.nativePreviousSwitch,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setNativePreviousSwitch(it)
                            },
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "启动应用时恢复播放",
                            checked = musicSettings.autoResume,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setAutoResume(it)
                            },
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "启停播放时淡入淡出",
                            checked = musicSettings.audioFade,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setAudioFade(it)
                            },
                        )
                    }
                    item {
                        SwitchPreference(
                            title = "允许与其他应用一起播放",
                            checked = musicSettings.allowPlayWithOthers,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                MusicLibrary.setAllowPlayWithOthers(it)
                                PlaybackController.applyAudioFocus()
                            },
                        )
                    }
                }
            }
        }
    }
}
