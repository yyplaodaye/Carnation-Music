package moe.melody.music.ui.effects.miuix

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.blur.Backdrop
import moe.melody.music.ui.utils.rememberSetting

val LocalAdvancedMaterialEnabled = staticCompositionLocalOf { true }

val LocalActiveBackdrop = staticCompositionLocalOf<Backdrop?> { null }

val LocalPageBackdrop = staticCompositionLocalOf<androidx.compose.runtime.State<Backdrop?>?> { null }

@Composable
fun rememberAdvancedMaterialEnabled(): Boolean = rememberSetting { it.advancedMaterial }

@Composable
fun rememberPopupBackdrop(): Backdrop? =
    LocalPageBackdrop.current?.value ?: LocalActiveBackdrop.current

val GlassSurfaceBlurRadius = 12.dp

@Composable
fun glassSurfaceMaterial(): moe.melody.music.ui.coui.GlassMaterial = moe.melody.music.ui.coui.GlassMaterial()
