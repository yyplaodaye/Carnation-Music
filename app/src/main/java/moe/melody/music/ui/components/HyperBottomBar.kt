package moe.melody.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.GridView
import io.github.suqi8.coui.kmp.icon.extended.Recent
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.ui.GlassCapsule
import moe.melody.music.ui.effects.coui.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.utils.BottomDockInset
import moe.melody.music.ui.utils.BottomFloatingHeight
import moe.melody.music.ui.utils.BottomFloatingWidthFraction

private val BottomNavIconScale = 27f / 25f
private val NavContentPadding = 8.dp
private const val NavContentFadeEnd = 0.5f
private const val CollapsedIconFadeStart = 0.46f
private val CollapsedIconSize = 30.dp

private fun String.unbreakableLabel(): String =
    if (length <= 1) this else chunked(1).joinToString("⁠")

private fun ImageVector.scaledBottomBarIcon(): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
    )
    val centerX = viewportWidth / 2f
    val centerY = viewportHeight / 2f

    fun addGroup(group: VectorGroup, isRoot: Boolean) {
        builder.addGroup(
            group.name,
            group.rotation,
            if (isRoot) centerX else group.pivotX,
            if (isRoot) centerY else group.pivotY,
            if (isRoot) group.scaleX * BottomNavIconScale else group.scaleX,
            if (isRoot) group.scaleY * BottomNavIconScale else group.scaleY,
            group.translationX,
            group.translationY,
            group.clipPathData,
        )
        group.forEach { node ->
            when (node) {
                is VectorGroup -> addGroup(node, false)
                is VectorPath -> builder.addPath(
                    node.pathData,
                    node.pathFillType,
                    node.name,
                    node.fill,
                    node.fillAlpha,
                    node.stroke,
                    node.strokeAlpha,
                    node.strokeLineWidth,
                    node.strokeLineCap,
                    node.strokeLineJoin,
                    node.strokeLineMiter,
                    node.trimPathStart,
                    node.trimPathEnd,
                    node.trimPathOffset,
                )
            }
        }
        builder.clearGroup()
    }

    addGroup(root, true)
    return builder.build()
}

@Composable
private fun CollapsedTabIcon(
    icons: List<ImageVector>,
    index: Int,
    iconAlpha: Float,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableIntStateOf(index) }
    var outgoing by remember { mutableIntStateOf(-1) }
    val stretch = remember { Animatable(1f) }

    LaunchedEffect(index) {
        if (index == shown) return@LaunchedEffect
        val from = shown
        shown = index
        outgoing = from
        stretch.snapTo(0f)
        stretch.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 324f,
                visibilityThreshold = 0.001f,
            ),
        )
        outgoing = -1
    }

    val p = stretch.value.coerceIn(0f, 1f)
    val scale = 0.86f + 0.14f * iconAlpha
    Box(
        modifier = modifier
            .size(CollapsedIconSize)
            .graphicsLayer {
                alpha = iconAlpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin.Center
            },
        contentAlignment = Alignment.Center,
    ) {
        val previous = outgoing
        if (previous >= 0) {
            Icon(
                imageVector = icons[previous],
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val k = (p / 0.6f).coerceIn(0f, 1f)
                        scaleX = 1f - k
                        scaleY = 1f - 0.12f * k
                        alpha = 1f - k
                        transformOrigin = TransformOrigin.Center
                    },
            )
        }
        Icon(
            imageVector = icons[shown],
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val grow = (p / 0.7f).coerceIn(0f, 1f)
                    scaleX = 0.06f + 0.94f * grow
                    scaleY = 0.9f + 0.1f * grow
                    alpha = (p * 1.4f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin.Center
                },
        )
    }
}

@Composable
internal fun HyperBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onExpandCollapsed: () -> Unit = {},
    hyperBackdrop: Backdrop? = null,
    widthFraction: Float = BottomFloatingWidthFraction,
    width: Dp? = null,
    expandedWidth: Dp? = null,
    collapse: Float = 0f,
    trailingAction: (@Composable () -> Unit)? = null,
    offsetX: Dp = 0.dp,
    offsetY: () -> Float = { 0f },
    collapsed: Boolean = false,
    presence: Float = 1f,
) {
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val barBackdrop = if (advancedMaterial) hyperBackdrop else null

    val melodyIcon = rememberMelodyLogoVector()
    val tabIcons = remember(melodyIcon) {
        listOf(
            melodyIcon.scaledBottomBarIcon(),
            COUIIcons.GridView.scaledBottomBarIcon(),
            COUIIcons.Recent.scaledBottomBarIcon(),
            COUIIcons.Settings.scaledBottomBarIcon(),
        )
    }
    val labels = remember { listOf("首页".unbreakableLabel(), "曲库".unbreakableLabel(), "记录".unbreakableLabel(), "设置".unbreakableLabel()) }
    val currentIndex = selectedTab.coerceIn(labels.indices)
    val p = collapse.coerceIn(0f, 1f)

    val slotWidth = if (expandedWidth != null) {
        ((expandedWidth - NavContentPadding * 2) / labels.size).coerceAtLeast(0.dp)
    } else {
        0.dp
    }
    val contentAlpha = (1f - p / NavContentFadeEnd).coerceIn(0f, 1f)
    val iconAlpha = ((p - CollapsedIconFadeStart) / (1f - CollapsedIconFadeStart)).coerceIn(0f, 1f)
    val collapsing = p > 0.001f

    val navShift: Dp = if (width != null && expandedWidth != null && expandedWidth > 0.dp) {
        val slotCenter = NavContentPadding + slotWidth * (currentIndex + 0.5f)
        (width / 2f - slotCenter) * p
    } else {
        0.dp
    }

    val accentColor = COUITheme.colorScheme.primaryText
    val unselectedColor = COUITheme.colorScheme.labelSecondary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = BottomDockInset)
            .offset(x = offsetX)
            .graphicsLayer {
                val shift = offsetY()
                if (shift != 0f) translationY = shift
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth(widthFraction))
                .height(BottomFloatingHeight)
                .graphicsLayer {
                    if (collapsing) {
                        val presenceValue = presence.coerceIn(0f, 1f)
                        alpha = presenceValue
                        val s = 0.82f + 0.18f * presenceValue
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin.Center
                    }
                }
                .floatingBarShadow(),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .floatingBarGlass(backdrop = barBackdrop, shape = GlassCapsule(), enabled = advancedMaterial),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(if (collapsing) Modifier.clip(GlassCapsule()) else Modifier),
            ) {
                if (contentAlpha > 0.002f) {
                    Row(
                        modifier = Modifier
                            .matchParentSize()
                            .then(if (expandedWidth != null) Modifier.width(expandedWidth) else Modifier.fillMaxWidth())
                            .offset(x = navShift)
                            .graphicsLayer { alpha = contentAlpha }
                            .padding(horizontal = NavContentPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        labels.forEachIndexed { index, label ->
                            val selected = index == currentIndex
                            val tint = if (selected) accentColor else unselectedColor
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(if (selected) COUITheme.colorScheme.secondaryButton else Color.Transparent)
                                    .clickable { onTabSelected(index) }
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = tabIcons[index],
                                        contentDescription = label,
                                        modifier = Modifier.size(24.dp),
                                        tint = tint,
                                    )
                                    Text(
                                        text = label,
                                        color = tint,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        trailingAction?.let { action ->
                            Box(modifier = Modifier.padding(start = 4.dp)) { action() }
                        }
                    }
                }

                if (iconAlpha > 0.002f) {
                    CollapsedTabIcon(
                        icons = tabIcons,
                        index = currentIndex,
                        iconAlpha = iconAlpha,
                        tint = accentColor,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                if (contentAlpha <= 0.002f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onExpandCollapsed,
                            ),
                    )
                }
            }
        }
    }
}
