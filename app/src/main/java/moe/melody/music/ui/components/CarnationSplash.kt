package moe.melody.music.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import moe.melody.music.R

private fun cClamp(x: Float): Float = maxOf(0f, minOf(1f, x))
private fun cSmooth(x: Float): Float { val v = cClamp(x); return v * v * (3f - 2f * v) }
private fun cCubic(x: Float): Float { val v = cClamp(x); return 1f - (1f - v) * (1f - v) * (1f - v) }
private fun cBack(x: Float, s: Float): Float {
    val t = cClamp(x) - 1f
    return 1f + (s + 1f) * t * t * t + s * t * t
}

/**
 * Cold-start brand animation for Plan C (pale blush ground, deep burgundy bloom, light rose note).
 * Total motion duration: 1.90s, followed by a 0.38s crossfade once the home UI has drawn a frame.
 */
@Composable
fun CarnationSplashOverlay(onRevealHome: () -> Unit) {
    var show by rememberSaveable { mutableStateOf(true) }
    if (!show) return

    val tState = remember { mutableFloatStateOf(0f) }
    val fadeState = remember { mutableFloatStateOf(0f) }
    val skipState = remember { mutableStateOf(false) }
    val density = LocalDensity.current.density

    LaunchedEffect(Unit) {
        var startNs = withFrameNanos { it }
        var homeRevealed = false
        // Phase 1: bloom & wordmark settle within ~0.96s; mount home underneath while static emblem holds.
        // Minimum hold 1.70s + 0.26s crossfade keeps perceived splash around 1.8-2.0s without stutter.
        while (isActive) {
            val now = withFrameNanos { it }
            if (skipState.value) {
                startNs = now - (1.72f * 1e9f).toLong()
                skipState.value = false
            }
            val sec = (now - startNs) / 1e9f
            tState.value = sec.coerceAtMost(1.90f)
            if (!homeRevealed && sec >= 0.92f) {
                homeRevealed = true
                onRevealHome()
            }
            if (sec >= 1.80f) break
        }

        if (!homeRevealed) {
            onRevealHome()
        }
        withFrameNanos { it }
        withFrameNanos { it }
        val fadeStart = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val fp = ((now - fadeStart) / 1e9f / 0.24f).coerceIn(0f, 1f)
            fadeState.value = fp
            if (fp >= 1f) break
        }
        show = false
    }

    BackHandler(enabled = true) { }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3EEF0))
            .pointerInput(Unit) {
                detectTapGestures {
                    if (tState.value > 0.30f && tState.value < 1.80f) skipState.value = true
                }
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - cSmooth(fadeState.value) },
        ) {
            val parentW = constraints.maxWidth.toFloat()
            val parentH = constraints.maxHeight.toFloat()
            val refPx = minOf(parentW * 0.62f, parentH * 0.38f)
            val boxSizeDp = (refPx / density).dp

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = cSmooth(tState.value / 0.40f) },
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x59F4AEBD), Color(0x00F3EEF0)),
                        center = Offset(size.width * 0.5f, size.height * 0.47f),
                        radius = refPx * 1.15f,
                    ),
                    radius = refPx * 1.15f,
                    center = Offset(size.width * 0.5f, size.height * 0.47f),
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = tState.value
                val scx = size.width * 0.5f
                val scy = size.height * 0.47f
                val ringSpecs = listOf(0.02f to 0.20f, 0.20f to 0.14f)
                for (spec in ringSpecs) {
                    val rt = (t - spec.first) / 0.85f
                    if (rt > 0f && rt < 1f) {
                        val rad = size.minDimension * 0.11f + size.minDimension * 0.36f * cCubic(rt)
                        val a = spec.second * (1f - rt) * (1f - rt)
                        drawCircle(
                            color = Color(0xFF8C2D4E).copy(alpha = a),
                            radius = rad,
                            center = Offset(scx, scy),
                            style = Stroke(width = 2.2f * (1f - rt) + 0.8f),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.align(Alignment.Center),
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(boxSizeDp)
                        .graphicsLayer {
                            val t = tState.value
                            val ft = (t - 0.03f) / 0.80f
                            val sc = 0.62f + 0.38f * cBack(ft, 1.10f)
                            scaleX = sc
                            scaleY = sc
                            rotationZ = -(1f - cCubic(ft)) * 8f
                            alpha = cSmooth((t - 0.01f) / 0.26f)
                        },
                ) {
                    Image(
                        painter = painterResource(R.drawable.carnation_splash_emblem),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Image(
                    painter = painterResource(R.drawable.carnation_wordmark),
                    contentDescription = "Carnation",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(boxSizeDp * 0.52f)
                        .graphicsLayer {
                            val wt = (tState.value - 0.40f) / 0.46f
                            alpha = cSmooth(wt)
                            translationY = (1f - cCubic(wt)) * 6f * density
                        },
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .height(1.5.dp)
                        .width(boxSizeDp * 0.12f)
                        .graphicsLayer {
                            scaleX = cSmooth((tState.value - 0.60f) / 0.36f)
                            alpha = cSmooth((tState.value - 0.60f) / 0.36f)
                        }
                        .background(Color(0xFF3A0C21)),
                )
            }
        }
    }
}
