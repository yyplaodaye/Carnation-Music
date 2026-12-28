package moe.melody.music.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.ArtworkColorCache
import moe.melody.music.music.CoverSize
import moe.melody.music.ui.effects.coui.CardGlassStyle
import moe.melody.music.ui.player.AlbumPalette
import io.github.suqi8.coui.kmp.theme.Colors
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme

internal data class AlbumArtwork(
    val bitmap: ImageBitmap,
    val palette: AlbumPalette?,
    val fallbackColor: Color?,
)

@Composable
internal fun rememberAlbumArtwork(cover: String?, excludeNearWhite: Boolean = false): AlbumArtwork? {
    var artwork by remember(if (excludeNearWhite) null else cover, excludeNearWhite) {
        mutableStateOf<AlbumArtwork?>(null)
    }
    LaunchedEffect(cover, excludeNearWhite) {
        val url = cover?.takeIf { it.isNotBlank() }
        if (url == null) {
            artwork = null
            return@LaunchedEffect
        }
        val bitmap = try {
            withContext(Dispatchers.Default) {
                (if (excludeNearWhite) CoverLoader.cachedBest(url) else null)
                    ?: CoverLoader.cached(url, CoverSize.LARGE.decode, pinned = true)
                    ?: CoverLoader.cached(url, CoverSize.LARGE.decode)
                    ?: CoverLoader.load(url, maxSize = CoverSize.LARGE.decode, foreground = true)
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { null } ?: return@LaunchedEffect
        val sample = ArtworkColorCache.sample(url, bitmap, excludeNearWhite)
        artwork = AlbumArtwork(bitmap, sample.palette, sample.fallbackColor)
    }
    return artwork
}

internal fun albumControlColors(palette: AlbumPalette?, dark: Boolean): Colors {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val accentRaw = palette?.accent ?: base.primary
    val primary = if (dark) accentRaw else lerp(accentRaw, Color.Black, 0.22f)
    val dominant = palette?.dominant ?: accentRaw
    val background = if (dark) lerp(base.background, dominant, 0.08f) else lerp(base.background, dominant, 0.05f)
    val cardBg = if (dark) lerp(base.cardBackground, dominant, 0.15f) else lerp(base.cardBackground, dominant, 0.10f)
    val card = if (dark) lerp(base.card, dominant, 0.18f) else lerp(base.card, dominant, 0.12f)
    val cardPressed = if (dark) lerp(base.cardPressed, dominant, 0.18f) else lerp(base.cardPressed, dominant, 0.12f)
    val surface = if (dark) lerp(base.surface, dominant, 0.12f) else lerp(base.surface, dominant, 0.08f)
    val onAccent = if (primary.luminance() > 0.55f) Color.Black else Color.White
    val secondaryBtn = if (dark) lerp(primary, cardBg, 0.38f) else lerp(primary, background, 0.36f)
    val secondaryContainer = if (dark) lerp(dominant, cardBg, 0.60f) else lerp(dominant, Color.White, 0.74f)
    return base.copy(
        primary = primary,
        onPrimary = onAccent,
        primaryText = primary,
        labelOnColor = onAccent,
        labelTertiary = primary,
        disable = lerp(primary, background, 0.62f),
        secondary = secondaryBtn.copy(alpha = 0.22f),
        secondaryButton = secondaryBtn,
        secondaryVariant = lerp(secondaryBtn, Color.Black, 0.14f),
        secondaryContainer = secondaryContainer,
        containerTheme = primary,
        containerThemeHalftone = primary.copy(alpha = 0.15f),
        background = background,
        backgroundWithCard = background,
        cardBackground = cardBg,
        card = card,
        cardPressed = cardPressed,
        surface = surface,
        surfaceWithCard = surface,
        outline = lerp(base.outline, dominant, 0.20f),
        divider = lerp(base.divider, dominant, 0.12f),
        sliderBackground = lerp(base.sliderBackground, dominant, 0.15f),
    )
}



internal fun albumControlCardStyle(dark: Boolean): CardGlassStyle = CardGlassStyle(
    enabled = true,
    alpha = if (dark) 0.58f else 0.64f,
    blurPx = 28f,
)
