package moe.melody.music.ui

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Stable
import moe.melody.music.ui.coui.GlassShape

@Stable
fun GlassCapsule(): GlassShape = GlassShape(
    CornerSize(50),
    CornerSize(50),
    CornerSize(50),
    CornerSize(50),
)
