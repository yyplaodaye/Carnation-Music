package moe.melody.music.ui.theme

import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import moe.melody.music.music.CoverSize
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.player.PlayerArtwork
import moe.melody.music.ui.utils.ThemeModeKey
import moe.melody.music.ui.utils.resolveDarkTheme
import moe.melody.music.ui.utils.savedThemeMode
import moe.melody.music.ui.utils.themePreferences
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController as CouiThemeController

private const val THEME_COLOR_KEY = "theme_color"
private const val THEME_COLOR_MIKU = "miku"
private const val THEME_COLOR_HYPEROS = "hyperos"
private const val THEME_COLOR_LUKA = "luka"
private const val THEME_COLOR_KAGAMINE = "kagamine"
private const val THEME_COLOR_ACCENT_RED = "red"

/** Application theme root backed solely by COUITheme. */
@Composable
fun HyperTheme(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.themePreferences() }
    val themeMode = remember { mutableStateOf(prefs.savedThemeMode()) }
    var themeColor by remember {
        mutableStateOf(prefs.getString(THEME_COLOR_KEY, THEME_COLOR_HYPEROS) ?: THEME_COLOR_HYPEROS)
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                ThemeModeKey -> {
                    themeMode.value = prefs.savedThemeMode()
                }
                THEME_COLOR_KEY -> {
                    themeColor = prefs.getString(THEME_COLOR_KEY, THEME_COLOR_HYPEROS) ?: THEME_COLOR_HYPEROS
                }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val systemDark = isSystemInDarkTheme()
    val dark = resolveDarkTheme(themeMode.value, systemDark)

    val dynamicColor = rememberDynamicColorConfig()
    val artworkSeed = rememberArtworkSeedColor(
        enabled = dynamicColor.enabled &&
            dynamicColor.source == MusicSettings.DYNAMIC_COLOR_SOURCE_ARTWORK,
    )
    val keyColor = if (
        dynamicColor.enabled && dynamicColor.source == MusicSettings.DYNAMIC_COLOR_SOURCE_ARTWORK
    ) {
        artworkSeed
    } else {
        null
    }

    val couiMode = when {
        dynamicColor.enabled && dark -> ColorSchemeMode.MonetDark
        dynamicColor.enabled && !dark -> ColorSchemeMode.MonetLight
        dark -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
    }
    val accent = presetPrimary(themeColor, dark = false)
    val darkAccent = presetPrimary(themeColor, dark = true)
    val couiController = remember(couiMode, keyColor, accent, darkAccent) {
        CouiThemeController(
            colorSchemeMode = couiMode,
            lightColors = couiLightColors(accent),
            darkColors = couiDarkColors(darkAccent),
            keyColor = keyColor,
        )
    }
    COUITheme(controller = couiController, content = content)
}

private fun presetPrimary(accentName: String, dark: Boolean): Color = when (accentName) {
    THEME_COLOR_MIKU -> MelodyAccents.Miku.color(dark)
    THEME_COLOR_LUKA -> MelodyAccents.Luka.color(dark)
    THEME_COLOR_KAGAMINE -> MelodyAccents.Kagamine.color(dark)
    THEME_COLOR_ACCENT_RED -> MelodyAccents.AccentRed.color(dark)
    else -> if (dark) ColorOsBlueDark else ColorOsBlueLight
}

@Composable
internal fun rememberDynamicColorEnabled(): Boolean {
    val flow = remember {
        MusicLibrary.settings.map { it.dynamicColor }.distinctUntilChanged()
    }
    val initial = remember(flow) { MusicLibrary.settings.value.dynamicColor }
    val enabled by flow.collectAsState(initial)
    return enabled
}

private data class DynamicColorConfig(
    val enabled: Boolean,
    val source: String,
)

@Composable
private fun rememberDynamicColorConfig(): DynamicColorConfig {
    val flow = remember {
        MusicLibrary.settings
            .map { DynamicColorConfig(it.dynamicColor, it.dynamicColorSource) }
            .distinctUntilChanged()
    }
    val initial = remember(flow) { MusicLibrary.settings.value }
    val config by flow.collectAsState(DynamicColorConfig(initial.dynamicColor, initial.dynamicColorSource))
    return config
}

@Composable
private fun rememberPlayingCoverUrl(): String? {
    val flow = remember {
        PlaybackController.state
            .map { state ->
                state.song?.let { StreamApi.coverUrl(it, CoverSize.LARGE.request).ifBlank { null } }
            }
            .distinctUntilChanged()
    }
    val url by flow.collectAsState(null)
    return url
}

@Composable
private fun rememberArtworkSeedColor(enabled: Boolean): Color? {
    if (!enabled) return null
    val url = rememberPlayingCoverUrl()
    var seed by remember { mutableStateOf<Color?>(null) }
    androidx.compose.runtime.LaunchedEffect(url) {
        if (url.isNullOrBlank()) {
            seed = null
            return@LaunchedEffect
        }
        val bitmap = runCatching { PlayerArtwork.load(url) }.getOrNull()?.first
        seed = if (bitmap == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                runCatching { bitmap.asAndroidBitmap().extractArtworkColor() }.getOrNull()
            }
        }
    }
    return seed
}
