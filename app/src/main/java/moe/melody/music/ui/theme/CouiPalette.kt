// ColorOS 17 (COUI 17) palette for Melody.
package moe.melody.music.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.suqi8.coui.kmp.theme.Colors
import io.github.suqi8.coui.kmp.theme.darkColorScheme as couiDarkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme as couiLightColorScheme

/** ColorOS 17 default accent (coui_color_primary_text_blue / couiColorLabelTheme). */
internal val ColorOsBlueLight = Color(0xFF0080FF)
internal val ColorOsBlueDark = Color(0xFF1A8CFF)

/** ColorOS 17 error (coui_color_error / coui_color_error_dark). */
private val ColorOsErrorLight = Color(0xFFDB382C)
private val ColorOsErrorDark = Color(0xFFFF6C61)

internal data class MelodyAccent(
    val light: Color,
    val dark: Color,
) {
    fun color(isDark: Boolean): Color = if (isDark) dark else light
}

internal object MelodyAccents {
    val ColorOs = MelodyAccent(ColorOsBlueLight, ColorOsBlueDark)
    val Miku = MelodyAccent(Color(0xFF00A99D), Color(0xFF3FCFC2))
    val Luka = MelodyAccent(Color(0xFFE0748C), Color(0xFFF099AC))
    val Kagamine = MelodyAccent(Color(0xFFD98800), Color(0xFFFFB84D))
    val AccentRed = MelodyAccent(Color(0xFFD93A49), Color(0xFFFF7079))
}

internal fun couiLightColors(accent: Color): Colors = couiLightColorScheme(
    cardBackground = Color(0xFFFFFFFF),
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

internal fun couiDarkColors(accent: Color): Colors = couiDarkColorScheme(
    cardBackground = Color(0xFF1E1E1E),
    card = Color(0x1AFFFFFF),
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

/** Smooth transition between two COUI palettes (used by artwork-tinted detail themes). */
internal fun lerpColors(from: Colors, to: Colors, fraction: Float): Colors {
    val f = fraction.coerceIn(0f, 1f)
    fun c(a: Color, b: Color) = lerp(a, b, f)
    return from.copy(
        primary = c(from.primary, to.primary),
        onPrimary = c(from.onPrimary, to.onPrimary),
        primaryText = c(from.primaryText, to.primaryText),
        labelOnColor = c(from.labelOnColor, to.labelOnColor),
        labelPrimary = c(from.labelPrimary, to.labelPrimary),
        labelSecondary = c(from.labelSecondary, to.labelSecondary),
        labelSecondaryVariant = c(from.labelSecondaryVariant, to.labelSecondaryVariant),
        labelTertiary = c(from.labelTertiary, to.labelTertiary),
        secondary = c(from.secondary, to.secondary),
        secondaryButton = c(from.secondaryButton, to.secondaryButton),
        containerTheme = c(from.containerTheme, to.containerTheme),
        containerThemeHalftone = c(from.containerThemeHalftone, to.containerThemeHalftone),
        background = c(from.background, to.background),
        backgroundWithCard = c(from.backgroundWithCard, to.backgroundWithCard),
        surface = c(from.surface, to.surface),
        surfaceWithCard = c(from.surfaceWithCard, to.surfaceWithCard),
        card = c(from.card, to.card),
        cardBackground = c(from.cardBackground, to.cardBackground),
        cardPressed = c(from.cardPressed, to.cardPressed),
        divider = c(from.divider, to.divider),
        error = c(from.error, to.error),
        sliderBackground = c(from.sliderBackground, to.sliderBackground),
    )
}
