// ColorOS 17 (COUI 17) palette for Melody.
//
// The values below are transcribed from COUI's own token definitions
// (io.github.suqi8.coui.kmp.theme.Colors, coui_color_* resources of settings_17.0.0), so both the
// ported COUI components and the screens that still render through Miuix share one ColorOS palette.
package moe.melody.music.ui.theme

import androidx.compose.ui.graphics.Color
import io.github.suqi8.coui.kmp.theme.Colors as CouiColors
import io.github.suqi8.coui.kmp.theme.darkColorScheme as couiDarkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme as couiLightColorScheme
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

/** ColorOS 17 default accent (coui_color_primary_text_blue / couiColorLabelTheme). */
internal val ColorOsBlueLight = Color(0xFF0080FF)
internal val ColorOsBlueDark = Color(0xFF1A8CFF)

/** ColorOS 17 error (coui_color_error / coui_color_error_dark). */
private val ColorOsErrorLight = Color(0xFFDB382C)
private val ColorOsErrorDark = Color(0xFFFF6C61)

/**
 * An accent for the ColorOS look. [light] is used on the light page, [dark] on the lifted dark one.
 */
internal data class MelodyAccent(
    val light: Color,
    val dark: Color,
) {
    fun color(isDark: Boolean): Color = if (isDark) dark else light
}

internal object MelodyAccents {
    /** COUI 17 default blue: the ColorOS system accent. */
    val ColorOs = MelodyAccent(ColorOsBlueLight, ColorOsBlueDark)

    /** Hatsune Miku teal, retuned to ColorOS contrast. */
    val Miku = MelodyAccent(Color(0xFF00A99D), Color(0xFF3FCFC2))

    /** Kagamine Rin / Luka / generic red accents. */
    val Luka = MelodyAccent(Color(0xFFE0748C), Color(0xFFF099AC))
    val Kagamine = MelodyAccent(Color(0xFFD98800), Color(0xFFFFB84D))
    val AccentRed = MelodyAccent(Color(0xFFD93A49), Color(0xFFFF7079))
}

// ---------------------------------------------------------------------------------------------
// COUI side
// ---------------------------------------------------------------------------------------------

/**
 * A COUI 17 scheme with [accent] applied to the theme-derived slots. Everything else keeps COUI's
 * own ColorOS defaults, which are already the real system values.
 */
internal fun couiLightColors(accent: Color): CouiColors = couiLightColorScheme(
    primary = accent,
    secondary = accent.copy(alpha = 0.15f),
    primaryText = accent,
    labelTheme = accent,
    link = accent,
    containerTheme = accent,
    containerThemeHalftone = accent.copy(alpha = 0.15f),
    textColorHighlight = accent.copy(alpha = 0.15f),
    disable = accent.copy(alpha = 0.30f),
    tips = accent,
    additional = accent,
    focusOutline = accent.copy(alpha = 0.40f),
    error = ColorOsErrorLight,
    errorTextBg = ColorOsErrorLight.copy(alpha = 0.30f),
    errorDisabled = ColorOsErrorLight.copy(alpha = 0.30f),
)

internal fun couiDarkColors(accent: Color): CouiColors = couiDarkColorScheme(
    primary = accent,
    secondary = accent.copy(alpha = 0.25f),
    primaryText = accent,
    labelTheme = accent,
    link = accent,
    containerTheme = accent,
    containerThemeHalftone = accent.copy(alpha = 0.25f),
    textColorHighlight = accent.copy(alpha = 0.25f),
    disable = accent.copy(alpha = 0.30f),
    tips = accent,
    additional = accent,
    focusOutline = accent.copy(alpha = 0.40f),
    error = ColorOsErrorDark,
    errorTextBg = ColorOsErrorDark,
    errorDisabled = ColorOsErrorDark.copy(alpha = 0.30f),
)

// ---------------------------------------------------------------------------------------------
// Miuix side (screens that have not been ported to COUI components yet)
// ---------------------------------------------------------------------------------------------

/**
 * The same ColorOS 17 palette expressed in Miuix's slot names, so unported screens stop looking
 * like HyperOS while the port proceeds screen by screen.
 */
internal fun colorOsLightMiuixColors(accent: Color): MiuixColors = miuixLightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryVariant = accent,
    onPrimaryVariant = Color.White,
    error = ColorOsErrorLight,
    onError = Color.White,
    errorContainer = Color(0xFFFDEAE9),
    onErrorContainer = ColorOsErrorLight,
    disabledPrimary = accent.copy(alpha = 0.30f),
    disabledOnPrimary = Color(0x8AFFFFFF),
    disabledPrimaryButton = accent.copy(alpha = 0.30f),
    disabledOnPrimaryButton = Color(0x8AFFFFFF),
    disabledPrimarySlider = accent.copy(alpha = 0.30f),
    primaryContainer = accent,
    onPrimaryContainer = Color.White,
    // ColorOS secondary buttons are the opaque neutral fill (couiColorContainerSolid).
    secondary = Color(0xFFEBEBEB),
    onSecondary = Color(0xE6000000),
    secondaryVariant = Color(0x14000000),
    onSecondaryVariant = Color(0x8A000000),
    disabledSecondary = Color(0x42000000),
    disabledOnSecondary = Color(0x42000000),
    disabledSecondaryVariant = Color(0x14000000),
    disabledOnSecondaryVariant = Color(0x42000000),
    secondaryContainer = Color(0xFFF0F1F2),
    onSecondaryContainer = Color(0xE6000000),
    secondaryContainerVariant = Color(0xFFF0F1F2),
    onSecondaryContainerVariant = Color(0x8A000000),
    // ColorOS tinted container instead of the HyperOS grey chip.
    tertiaryContainer = Color(0xFFF0F1F2),
    onTertiaryContainer = accent,
    tertiaryContainerVariant = Color(0xFFF0F1F2),
    // Page background behind cards is couiColorBackgroundWithCard (#F0F1F2).
    background = Color(0xFFF0F1F2),
    onBackground = Color(0xE6000000),
    onBackgroundVariant = Color(0x8A000000),
    surface = Color.White,
    onSurface = Color(0xE6000000),
    // Cards: couiColorCard #FFFFFF with #E6E6E6 when pressed.
    surfaceVariant = Color.White,
    onSurfaceSecondary = Color(0x8A000000),
    onSurfaceVariantSummary = Color(0x66000000),
    onSurfaceVariantActions = Color(0x42000000),
    disabledOnSurface = Color(0x42000000),
    surfaceContainer = Color.White,
    onSurfaceContainer = Color(0xE6000000),
    onSurfaceContainerVariant = Color(0x66000000),
    surfaceContainerHigh = Color(0xFFE6E6E6),
    onSurfaceContainerHigh = Color(0x42000000),
    surfaceContainerHighest = Color.White,
    onSurfaceContainerHighest = Color(0xE6000000),
    outline = Color(0x1F000000),
    dividerLine = Color(0x1F000000),
    windowDimming = Color(0x33000000),
    sliderKeyPoint = Color(0x42000000),
    sliderKeyPointForeground = accent,
    sliderBackground = Color(0x1F000000),
)

internal fun colorOsDarkMiuixColors(accent: Color): MiuixColors = miuixDarkColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryVariant = accent,
    onPrimaryVariant = Color.White,
    error = ColorOsErrorDark,
    onError = Color.White,
    errorContainer = Color(0xFF3A1F1E),
    onErrorContainer = ColorOsErrorDark,
    disabledPrimary = accent.copy(alpha = 0.30f),
    disabledOnPrimary = Color(0x29FFFFFF),
    disabledPrimaryButton = accent.copy(alpha = 0.30f),
    disabledOnPrimaryButton = Color(0x29FFFFFF),
    disabledPrimarySlider = accent.copy(alpha = 0.30f),
    primaryContainer = accent,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF262626),
    onSecondary = Color(0xE6FFFFFF),
    secondaryVariant = Color(0x26FFFFFF),
    onSecondaryVariant = Color(0x8AFFFFFF),
    disabledSecondary = Color(0x4DFFFFFF),
    disabledOnSecondary = Color(0x4DFFFFFF),
    disabledSecondaryVariant = Color(0x26FFFFFF),
    disabledOnSecondaryVariant = Color(0x4DFFFFFF),
    secondaryContainer = Color(0xFF1E1E1E),
    onSecondaryContainer = Color(0xE6FFFFFF),
    secondaryContainerVariant = Color(0xFF1E1E1E),
    onSecondaryContainerVariant = Color(0x8AFFFFFF),
    tertiaryContainer = Color(0xFF1E1E1E),
    onTertiaryContainer = accent,
    tertiaryContainerVariant = Color(0xFF1E1E1E),
    // ColorOS dark page background is pure black (couiColorBackground #000000).
    background = Color(0xFF000000),
    onBackground = Color(0xE6FFFFFF),
    onBackgroundVariant = Color(0x8AFFFFFF),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xE6FFFFFF),
    // Dark cards are translucent white (couiColorCard #1AFFFFFF), pressed #33FFFFFF.
    surfaceVariant = Color(0x1AFFFFFF),
    onSurfaceSecondary = Color(0x8AFFFFFF),
    onSurfaceVariantSummary = Color(0x66FFFFFF),
    onSurfaceVariantActions = Color(0x4DFFFFFF),
    disabledOnSurface = Color(0x4DFFFFFF),
    surfaceContainer = Color(0x1AFFFFFF),
    onSurfaceContainer = Color(0xE6FFFFFF),
    onSurfaceContainerVariant = Color(0x66FFFFFF),
    surfaceContainerHigh = Color(0x33FFFFFF),
    onSurfaceContainerHigh = Color(0x4DFFFFFF),
    surfaceContainerHighest = Color(0xFF333333),
    onSurfaceContainerHighest = Color(0xE6FFFFFF),
    outline = Color(0x33FFFFFF),
    dividerLine = Color(0x33FFFFFF),
    windowDimming = Color(0x66000000),
    sliderKeyPoint = Color(0x4DFFFFFF),
    sliderKeyPointForeground = accent,
    sliderBackground = Color(0x33FFFFFF),
)
