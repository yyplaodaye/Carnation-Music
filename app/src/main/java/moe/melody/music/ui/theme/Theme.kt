package moe.melody.music.ui.theme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import android.content.SharedPreferences
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode as CouiColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController as CouiThemeController

private const val THEME_COLOR_KEY = "theme_color"

private const val THEME_COLOR_MIKU = "miku"

private const val THEME_COLOR_HYPEROS = "hyperos"

private const val THEME_COLOR_LUKA = "luka"

private const val THEME_COLOR_KAGAMINE = "kagamine"

private const val THEME_COLOR_ACCENT_RED = "red"

// The UI is ColorOS 17 (COUI 17). Every preset is the same ColorOS palette with a different
// accent; see CouiPalette.kt for the token values and their COUI sources.
private fun colorOsLightColors(): Colors = colorOsLightMiuixColors(MelodyAccents.ColorOs.light)

private fun colorOsDarkColors(): Colors = colorOsDarkMiuixColors(MelodyAccents.ColorOs.dark)

private fun mikuLightColors(): Colors = colorOsLightMiuixColors(MelodyAccents.Miku.light)

private fun mikuDarkColors(): Colors = colorOsDarkMiuixColors(MelodyAccents.Miku.dark)

private fun accentLightColors(accent: MelodyAccent): Colors = colorOsLightMiuixColors(accent.light)

private fun accentDarkColors(accent: MelodyAccent): Colors = colorOsDarkMiuixColors(accent.dark)

@Composable
fun HyperTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.themePreferences() }
    val themeMode = remember { mutableStateOf(prefs.savedThemeMode()) }
    val themeColor = remember {
        mutableStateOf(prefs.getString(THEME_COLOR_KEY, THEME_COLOR_HYPEROS) ?: THEME_COLOR_HYPEROS)
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                ThemeModeKey -> {
                    themeMode.value = prefs.savedThemeMode()
                }
                THEME_COLOR_KEY -> {
                    themeColor.value = prefs.getString(THEME_COLOR_KEY, THEME_COLOR_HYPEROS)
                        ?: THEME_COLOR_HYPEROS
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
    val presetColors = remember(themeMode.value, themeColor.value, dark) {
        when (themeColor.value) {
            THEME_COLOR_MIKU -> if (dark) mikuDarkColors() else mikuLightColors()
            THEME_COLOR_LUKA -> {
                if (dark) accentDarkColors(MelodyAccents.Luka) else accentLightColors(MelodyAccents.Luka)
            }
            THEME_COLOR_KAGAMINE -> {
                if (dark) accentDarkColors(MelodyAccents.Kagamine) else accentLightColors(MelodyAccents.Kagamine)
            }
            THEME_COLOR_ACCENT_RED -> {
                if (dark) accentDarkColors(MelodyAccents.AccentRed) else accentLightColors(MelodyAccents.AccentRed)
            }
            else -> if (dark) colorOsDarkColors() else colorOsLightColors()
        }
    }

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

    val controllerMode = if (dynamicColor.enabled) {
        if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
    } else {
        if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light
    }
    val themeController = remember(controllerMode, keyColor) {
        ThemeController(colorSchemeMode = controllerMode, keyColor = keyColor)
    }
    val targetColors = if (dynamicColor.enabled) themeController.currentColors() else presetColors

    val themeKey = "${themeMode.value}|${themeColor.value}|$dark|${targetColors.primary.toArgb()}|" +
        "${keyColor?.toArgb() ?: 0}"
    val paletteKey = "${themeMode.value}|${themeColor.value}|$dark"
    var displayColors by remember { mutableStateOf(targetColors) }
    var lastPaletteKey by remember { mutableStateOf(paletteKey) }
    var themeEffectArmed by remember { mutableStateOf(false) }
    LaunchedEffect(themeKey) {
        if (!themeEffectArmed) {
            themeEffectArmed = true
            lastPaletteKey = paletteKey
            displayColors = targetColors
            return@LaunchedEffect
        }

        val artworkOnly = lastPaletteKey == paletteKey
        lastPaletteKey = paletteKey
        val start = displayColors
        val target = targetColors
        if (artworkOnly) delay(400L)
        val anim = Animatable(0f)
        anim.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) {
            displayColors = lerpColors(start, target, value)
        }
    }

    val animatedColors = miuixLocalColors
    val couiMode = when (controllerMode) {
        ColorSchemeMode.System -> CouiColorSchemeMode.System
        ColorSchemeMode.Light -> CouiColorSchemeMode.Light
        ColorSchemeMode.Dark -> CouiColorSchemeMode.Dark
        ColorSchemeMode.MonetSystem -> CouiColorSchemeMode.MonetSystem
        ColorSchemeMode.MonetLight -> CouiColorSchemeMode.MonetLight
        ColorSchemeMode.MonetDark -> CouiColorSchemeMode.MonetDark
    }
    val couiController = remember(couiMode, keyColor, themeColor.value) {
        CouiThemeController(
            colorSchemeMode = couiMode,
            lightColors = couiLightColors(presetPrimary(themeColor.value, dark = false)),
            darkColors = couiDarkColors(presetPrimary(themeColor.value, dark = true)),
            keyColor = keyColor,
        )
    }
    val themedContent: @Composable () -> Unit = {
        CompositionLocalProvider(animatedColors provides displayColors, content = content)
    }
    COUITheme(controller = couiController) {
        MiuixTheme(controller = themeController, content = themedContent)
    }
}

/** The accent color a Melody preset resolves to, in the COUI (ColorOS 17) variants. */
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
    LaunchedEffect(url) {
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

internal fun lerpColors(from: Colors, to: Colors, fraction: Float): Colors {
    val f = fraction.coerceIn(0f, 1f)
    fun c(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color) = lerp(a, b, f)
    return from.copy(
        primary = c(from.primary, to.primary),
        onPrimary = c(from.onPrimary, to.onPrimary),
        primaryVariant = c(from.primaryVariant, to.primaryVariant),
        onPrimaryVariant = c(from.onPrimaryVariant, to.onPrimaryVariant),
        error = c(from.error, to.error),
        onError = c(from.onError, to.onError),
        errorContainer = c(from.errorContainer, to.errorContainer),
        onErrorContainer = c(from.onErrorContainer, to.onErrorContainer),
        disabledPrimary = c(from.disabledPrimary, to.disabledPrimary),
        disabledOnPrimary = c(from.disabledOnPrimary, to.disabledOnPrimary),
        disabledPrimaryButton = c(from.disabledPrimaryButton, to.disabledPrimaryButton),
        disabledOnPrimaryButton = c(from.disabledOnPrimaryButton, to.disabledOnPrimaryButton),
        disabledPrimarySlider = c(from.disabledPrimarySlider, to.disabledPrimarySlider),
        primaryContainer = c(from.primaryContainer, to.primaryContainer),
        onPrimaryContainer = c(from.onPrimaryContainer, to.onPrimaryContainer),
        secondary = c(from.secondary, to.secondary),
        onSecondary = c(from.onSecondary, to.onSecondary),
        secondaryVariant = c(from.secondaryVariant, to.secondaryVariant),
        onSecondaryVariant = c(from.onSecondaryVariant, to.onSecondaryVariant),
        disabledSecondary = c(from.disabledSecondary, to.disabledSecondary),
        disabledOnSecondary = c(from.disabledOnSecondary, to.disabledOnSecondary),
        disabledSecondaryVariant = c(from.disabledSecondaryVariant, to.disabledSecondaryVariant),
        disabledOnSecondaryVariant = c(from.disabledOnSecondaryVariant, to.disabledOnSecondaryVariant),
        secondaryContainer = c(from.secondaryContainer, to.secondaryContainer),
        onSecondaryContainer = c(from.onSecondaryContainer, to.onSecondaryContainer),
        secondaryContainerVariant = c(from.secondaryContainerVariant, to.secondaryContainerVariant),
        onSecondaryContainerVariant = c(from.onSecondaryContainerVariant, to.onSecondaryContainerVariant),
        tertiaryContainer = c(from.tertiaryContainer, to.tertiaryContainer),
        onTertiaryContainer = c(from.onTertiaryContainer, to.onTertiaryContainer),
        tertiaryContainerVariant = c(from.tertiaryContainerVariant, to.tertiaryContainerVariant),
        background = c(from.background, to.background),
        onBackground = c(from.onBackground, to.onBackground),
        onBackgroundVariant = c(from.onBackgroundVariant, to.onBackgroundVariant),
        surface = c(from.surface, to.surface),
        onSurface = c(from.onSurface, to.onSurface),
        surfaceVariant = c(from.surfaceVariant, to.surfaceVariant),
        onSurfaceSecondary = c(from.onSurfaceSecondary, to.onSurfaceSecondary),
        onSurfaceVariantSummary = c(from.onSurfaceVariantSummary, to.onSurfaceVariantSummary),
        onSurfaceVariantActions = c(from.onSurfaceVariantActions, to.onSurfaceVariantActions),
        disabledOnSurface = c(from.disabledOnSurface, to.disabledOnSurface),
        surfaceContainer = c(from.surfaceContainer, to.surfaceContainer),
        onSurfaceContainer = c(from.onSurfaceContainer, to.onSurfaceContainer),
        onSurfaceContainerVariant = c(from.onSurfaceContainerVariant, to.onSurfaceContainerVariant),
        surfaceContainerHigh = c(from.surfaceContainerHigh, to.surfaceContainerHigh),
        onSurfaceContainerHigh = c(from.onSurfaceContainerHigh, to.onSurfaceContainerHigh),
        surfaceContainerHighest = c(from.surfaceContainerHighest, to.surfaceContainerHighest),
        onSurfaceContainerHighest = c(from.onSurfaceContainerHighest, to.onSurfaceContainerHighest),
        outline = c(from.outline, to.outline),
        dividerLine = c(from.dividerLine, to.dividerLine),
        windowDimming = c(from.windowDimming, to.windowDimming),
        sliderKeyPoint = c(from.sliderKeyPoint, to.sliderKeyPoint),
        sliderKeyPointForeground = c(from.sliderKeyPointForeground, to.sliderKeyPointForeground),
        sliderBackground = c(from.sliderBackground, to.sliderBackground),
    )
}
