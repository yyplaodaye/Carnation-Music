package moe.melody.music.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import moe.melody.music.R

private data class Wedge(
    val resId: Int,
    val leftN: Float,
    val topN: Float,
    val wN: Float,
    val hN: Float,
    val pivX: Float,
    val pivY: Float,
)

private val CARNATION_OUTER = listOf(
    Wedge(R.drawable.carnation_o_0, -0.36148f, 0.08115f, 0.36557f, 0.36148f, 0.98879f, -0.22449f),
    Wedge(R.drawable.carnation_o_1, -0.50410f, -0.00246f, 0.42951f, 0.36639f, 1.17366f, 0.00671f),
    Wedge(R.drawable.carnation_o_2, -0.49836f, -0.30902f, 0.44344f, 0.31311f, 1.12384f, 0.98691f),
    Wedge(R.drawable.carnation_o_3, -0.30984f, -0.41475f, 0.31311f, 0.38279f, 0.98953f, 1.08351f),
    Wedge(R.drawable.carnation_o_4, -0.00328f, -0.41721f, 0.31148f, 0.31967f, 0.01053f, 1.30513f),
    Wedge(R.drawable.carnation_o_5, 0.02869f, -0.30656f, 0.46393f, 0.30984f, -0.06184f, 0.98942f),
    Wedge(R.drawable.carnation_o_6, 0.09344f, -0.00328f, 0.40574f, 0.36967f, -0.23030f, 0.00887f),
    Wedge(R.drawable.carnation_o_7, -0.00246f, 0.09918f, 0.36967f, 0.34180f, 0.00665f, -0.29017f),
)

private val CARNATION_INNER = listOf(
    Wedge(R.drawable.carnation_i_0, -0.16639f, 0.14016f, 0.30656f, 0.30082f, 0.54278f, -0.46594f),
    Wedge(R.drawable.carnation_i_1, -0.45410f, 0.05164f, 0.42541f, 0.36393f, 1.06744f, -0.14189f),
    Wedge(R.drawable.carnation_i_2, -0.50410f, -0.16311f, 0.42623f, 0.31230f, 1.18269f, 0.52231f),
    Wedge(R.drawable.carnation_i_3, -0.40328f, -0.34918f, 0.37869f, 0.32049f, 1.06494f, 1.08951f),
    Wedge(R.drawable.carnation_i_4, -0.13770f, -0.41475f, 0.28361f, 0.35082f, 0.48555f, 1.18224f),
    Wedge(R.drawable.carnation_i_5, 0.04508f, -0.35164f, 0.35164f, 0.29262f, -0.12821f, 1.20168f),
    Wedge(R.drawable.carnation_i_6, 0.07541f, -0.15820f, 0.42377f, 0.32377f, -0.17795f, 0.48861f),
    Wedge(R.drawable.carnation_i_7, 0.05738f, 0.05328f, 0.39016f, 0.36148f, -0.14706f, -0.14739f),
)

private val CARNATION_NOTE = Wedge(R.drawable.carnation_note, -0.15410f, -0.27459f, 0.53279f, 0.49672f, 0.28923f, 0.55281f)

private fun cClamp(x: Float): Float = maxOf(0f, minOf(1f, x))
private fun cSmooth(x: Float): Float { val v = cClamp(x); return v * v * (3f - 2f * v) }
private fun cCubic(x: Float): Float { val v = cClamp(x); return 1f - (1f - v) * (1f - v) * (1f - v) }
private fun cBack(x: Float, s: Float): Float {
    val t = cClamp(x) - 1f
    return 1f + (s + 1f) * t * t * t + s * t * t
}

/**
 * Cold-start brand animation: 1.90s total after first app frame.
 * Heavy home UI is composed only after petals settle (at 1.18s) so motion never drops frames.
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
        // Phase 1: exclusive 1.90s motion (no heavy home composition on main thread)
        var startNs = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            if (skipState.value) {
                startNs = now - (1.90f * 1e9f).toLong()
                skipState.value = false
            }
            val sec = (now - startNs) / 1e9f
            tState.value = sec.coerceAtMost(1.90f)
            if (sec >= 1.90f) break
        }

        // Phase 2: mount home underneath; wait until it actually draws a frame, then crossfade 0.38s
        onRevealHome()
        withFrameNanos { it }
        withFrameNanos { it }
        withFrameNanos { it }
        val fadeStart = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val fp = ((now - fadeStart) / 1e9f / 0.38f).coerceIn(0f, 1f)
            fadeState.value = fp
            if (fp >= 1f) break
        }
        show = false
    }

    BackHandler(enabled = true) { }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF2B0B1E))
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
            val refPx = parentW * 0.62f
            val boxSizeDp = (refPx / density).dp

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = cSmooth(tState.value / 0.40f) },
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF5E183C), Color(0x002B0B1E)),
                        center = Offset(size.width * 0.5f, size.height * 0.47f),
                        radius = refPx * 1.05f,
                    ),
                    radius = refPx * 1.05f,
                    center = Offset(size.width * 0.5f, size.height * 0.47f),
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = tState.value
                val scx = size.width * 0.5f
                val scy = size.height * 0.47f
                val ringSpecs = listOf(0.02f to 0.34f, 0.20f to 0.24f)
                for (spec in ringSpecs) {
                    val rt = (t - spec.first) / 0.85f
                    if (rt > 0f && rt < 1f) {
                        val rad = size.minDimension * 0.12f + size.minDimension * 0.38f * cCubic(rt)
                        val a = spec.second * (1f - rt) * (1f - rt)
                        drawCircle(
                            color = Color(0xFFF26B7A).copy(alpha = a),
                            radius = rad,
                            center = Offset(scx, scy),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.4f * (1f - rt) + 0.8f),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.align(Alignment.Center),
            ) {
                Box(modifier = Modifier.requiredSize(boxSizeDp)) {
                    CARNATION_OUTER.forEachIndexed { idx, w ->
                        WedgeImage(
                            w = w,
                            density = density,
                            refPx = refPx,
                            rotDegProvider = {
                                val delay = 0.02f + idx * 0.026f
                                -(1f - cCubic((tState.value - delay) / 0.68f)) * 32f
                            },
                            scaleProvider = {
                                val delay = 0.02f + idx * 0.026f
                                0.72f + 0.28f * cBack((tState.value - delay) / 0.68f, 1.15f)
                            },
                            alphaProvider = { 1f },
                        )
                    }

                    CARNATION_INNER.forEachIndexed { idx, w ->
                        WedgeImage(
                            w = w,
                            density = density,
                            refPx = refPx,
                            rotDegProvider = {
                                val delay = 0.08f + idx * 0.022f
                                (1f - cCubic((tState.value - delay) / 0.62f)) * 24f
                            },
                            scaleProvider = {
                                val delay = 0.08f + idx * 0.022f
                                0.45f + 0.55f * cBack((tState.value - delay) / 0.62f, 1.35f)
                            },
                            alphaProvider = {
                                val delay = 0.08f + idx * 0.022f
                                0.65f + 0.35f * cClamp((tState.value - delay) / 0.14f)
                            },
                        )
                    }

                    WedgeImage(
                        w = CARNATION_NOTE,
                        density = density,
                        refPx = refPx,
                        rotDegProvider = { 0f },
                        scaleProvider = {
                            val pt = (tState.value - 0.22f) / 0.46f
                            if (tState.value < 0.22f) 0.85f else (0.85f + 0.15f * cBack(pt, 1.5f)) + 0.15f * (1f - cBack(pt, 1.5f))
                        },
                        alphaProvider = { 1f },
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Image(
                    painter = painterResource(R.drawable.carnation_wordmark),
                    contentDescription = "Carnation",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(boxSizeDp * 0.60f)
                        .graphicsLayer {
                            val wt = (tState.value - 0.40f) / 0.46f
                            alpha = cSmooth(wt)
                            translationY = (1f - cCubic(wt)) * 6f * density
                        },
                )

                Spacer(modifier = Modifier.height(13.dp))

                Box(
                    modifier = Modifier
                        .height(1.5.dp)
                        .width(boxSizeDp * 0.16f)
                        .graphicsLayer {
                            scaleX = cSmooth((tState.value - 0.60f) / 0.36f)
                            alpha = cSmooth((tState.value - 0.60f) / 0.36f)
                        }
                        .background(Color(0xFFF26B7A)),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.WedgeImage(
    w: Wedge,
    density: Float,
    refPx: Float,
    rotDegProvider: () -> Float,
    scaleProvider: () -> Float,
    alphaProvider: () -> Float,
) {
    val childWPx = w.wN * refPx
    val childHPx = w.hN * refPx
    Image(
        painter = painterResource(w.resId),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .align(Alignment.Center)
            .requiredSize(
                width = (childWPx / density).dp,
                height = (childHPx / density).dp,
            )
            .graphicsLayer {
                val rot = rotDegProvider()
                val sc = scaleProvider()
                alpha = alphaProvider()
                rotationZ = rot
                scaleX = sc
                scaleY = sc
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                val vx = (w.pivX - 0.5f) * childWPx
                val vy = (w.pivY - 0.5f) * childHPx
                val rad = Math.toRadians(rot.toDouble())
                val cs = kotlin.math.cos(rad).toFloat()
                val sn = kotlin.math.sin(rad).toFloat()
                translationX = -sc * (cs * vx - sn * vy)
                translationY = -sc * (sn * vx + cs * vy)
            },
    )
}
