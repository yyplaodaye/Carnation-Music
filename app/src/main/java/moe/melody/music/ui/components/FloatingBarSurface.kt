package moe.melody.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.ui.utils.isAppDarkTheme

@Composable
internal fun hyperSurfaceColor(): Color = COUITheme.colorScheme.backgroundWithCard

@Composable
internal fun Modifier.floatingBarGlass(
    backdrop: Backdrop?,
    shape: Shape,
    enabled: Boolean,
): Modifier = this
    .clip(shape)
    .background(hyperSurfaceColor())
    .border(0.5.dp, COUITheme.colorScheme.divider, shape)

@Composable
internal fun Modifier.floatingBarShadow(alphaScale: Float = 1f): Modifier {
    val shadowAlpha = (if (isAppDarkTheme()) 0.2f else 0.1f) * alphaScale
    return this.dropShadow(
        shape = RoundedCornerShape(percent = 50),
        block = {
            radius = 10.dp.toPx()
            offset = Offset.Zero
            color = Color.Black
            alpha = shadowAlpha
        },
    )
}
