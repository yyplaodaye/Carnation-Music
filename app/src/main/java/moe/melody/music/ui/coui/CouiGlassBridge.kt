package moe.melody.music.ui.coui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.ListPopupDefaults
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.SegmentButton
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar
import io.github.suqi8.coui.kmp.basic.TabRow
import io.github.suqi8.coui.kmp.basic.TabRowColors
import io.github.suqi8.coui.kmp.basic.TabRowDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Ok
import io.github.suqi8.coui.kmp.icon.extended.Close
import io.github.suqi8.coui.kmp.icon.extended.Close
import io.github.suqi8.coui.kmp.layout.BottomSheetDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowBottomSheet
import io.github.suqi8.coui.kmp.window.WindowListPopup
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Motion & navigation springs
// ---------------------------------------------------------------------------

val PagerNavigationSpringSpec: SpringSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 380f)

suspend fun PagerState.springAnimateToPage(targetPage: Int) {
    animateScrollToPage(targetPage)
}

object GlassMotion {
    fun navShowHide(): SpringSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 380f)
}

data class GlassShadow(
    val radius: Float = 24f,
    val offsetX: Float = 0f,
    val offsetY: Float = 6f,
)

object GlassShadows {
    val Regular = GlassShadow(radius = 24f, offsetY = 6f)
    val Float = GlassShadow(radius = 16f, offsetY = 4f)
}

object GlassDefaults {
    const val SourceDensity: Float = 1f
}

// ---------------------------------------------------------------------------
// Top bar bridge backed by COUI TopAppBar / SmallTopAppBar
// ---------------------------------------------------------------------------

object GlassTopAppBarDefaults {
    val HorizontalPadding: Dp = 12.dp
    val ButtonSize: Dp = 44.dp
    val ProgressiveBlurRadius: Dp = 32.dp
}

@Composable
fun GlassTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    largeTitle: String = title,
    subtitle: String = "",
    expandable: Boolean = true,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    backdrop: Backdrop? = null,
    progressiveBlur: Boolean = false,
    defaultWindowInsetsPadding: Boolean = false,
    isContentScrolled: Boolean = false,
    titleAlpha: () -> Float = { 1f },
    bandBrush: Brush? = null,
    bandOverhang: Dp = 0.dp,
    centerObstructionStart: Dp = Dp.Unspecified,
    bottomContent: @Composable () -> Unit = {},
) {
    val combinedModifier = modifier.then(contentModifier)
    if (expandable) {
        TopAppBar(
            title = title,
            largeTitle = largeTitle,
            subtitle = subtitle,
            color = Color.Transparent,
            showDivider = false,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            defaultWindowInsetsPadding = defaultWindowInsetsPadding,
            bottomContent = bottomContent,
            modifier = combinedModifier,
        )
    } else {
        SmallTopAppBar(
            title = title,
            subtitle = subtitle,
            color = Color.Transparent,
            showDivider = false,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            defaultWindowInsetsPadding = defaultWindowInsetsPadding,
            bottomContent = bottomContent,
            modifier = combinedModifier,
        )
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    surfaceAlpha: Float = 1f,
    backdrop: Backdrop? = null,
    inheritTopBarMaterial: Boolean = true,
    fill: Color? = null,
    size: Dp? = null,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = (if (size != null) modifier.size(size) else modifier).graphicsLayer { alpha = surfaceAlpha },
        material = false,
        backgroundColor = fill ?: Color.Transparent,
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Tabs backed by COUI TabRow / SegmentButton
// ---------------------------------------------------------------------------

object GlassTabRowDefaults {
    val Height: Dp = 40.dp

    @Composable
    fun primaryColors(): TabRowColors = TabRowDefaults.underlineColors()
}

@Composable
fun GlassTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    surfaceAlpha: Float = 1f,
    height: Dp = GlassTabRowDefaults.Height,
    colors: TabRowColors = TabRowDefaults.underlineColors(),
) {
    if (tabs.isEmpty()) return
    TabRow(
        tabs = tabs,
        selectedTabIndex = selectedIndex.coerceIn(0, tabs.lastIndex),
        onTabSelected = onSelect,
        modifier = modifier.graphicsLayer { alpha = surfaceAlpha },
        colors = colors,
    )
}

@Composable
fun GlassScrollableTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    colors: TabRowColors = TabRowDefaults.underlineColors(),
) {
    if (tabs.isEmpty()) return
    TabRow(
        tabs = tabs,
        selectedTabIndex = selectedIndex.coerceIn(0, tabs.lastIndex),
        onTabSelected = onSelect,
        modifier = modifier.padding(contentPadding),
        colors = colors,
    )
}

@Composable
fun GlassSegmentedTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    surfaceAlpha: Float = 1f,
    trackColor: Color = Color.Transparent,
    shadow: Any? = null,
    alpha: Float = 1f,
) {
    if (tabs.isEmpty()) return
    SegmentButton(
        items = tabs,
        selectedIndex = selectedIndex.coerceIn(0, tabs.lastIndex),
        onSelectedIndexChange = onSelect,
        modifier = modifier.graphicsLayer { this.alpha = surfaceAlpha * alpha },
    )
}

// ---------------------------------------------------------------------------
// Wide-screen rail state & layout constants
// ---------------------------------------------------------------------------

object GlassNavigationRailDefaults {
    val ExpandedWidth: Dp = 250.dp
    val Margin: Dp = 12.dp
    val CollapsedHeight: Dp = 44.dp
    val CollapsedTop: Dp = 8.dp
}

class GlassNavigationRailState(initialExpanded: Boolean) {
    var expanded: Boolean by mutableStateOf(initialExpanded)
    internal val morph = Animatable(if (initialExpanded) 1f else 0f)
    val progress: Float get() = morph.value
    var collapsedStart: Dp by mutableStateOf(0.dp)
    var collapsedWidth: Dp by mutableStateOf(72.dp)

    companion object {
        val Saver: Saver<GlassNavigationRailState, Boolean> = Saver(
            save = { it.expanded },
            restore = { GlassNavigationRailState(it) },
        )
    }
}

@Composable
fun rememberGlassNavigationRailState(initialExpanded: Boolean = true): GlassNavigationRailState {
    val state = rememberSaveable(saver = GlassNavigationRailState.Saver) {
        GlassNavigationRailState(initialExpanded)
    }
    LaunchedEffect(state.expanded) {
        state.morph.animateTo(
            targetValue = if (state.expanded) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        )
    }
    return state
}

// ---------------------------------------------------------------------------
// Anchor popups backed by COUI WindowListPopup
// ---------------------------------------------------------------------------

class GlassPopupAnchor {
    var bounds: Rect? by mutableStateOf(null)
}

@Composable
fun rememberGlassPopupAnchor(): GlassPopupAnchor = remember { GlassPopupAnchor() }

fun Modifier.glassPopupAnchor(
    anchor: GlassPopupAnchor,
    cornerRadius: Dp = 0.dp,
    floating: Boolean = false,
): Modifier = this.onGloballyPositioned { anchor.bounds = it.boundsInWindow() }

fun Modifier.glassPopupAnchorContent(anchor: GlassPopupAnchor): Modifier = this

internal fun anchorPositionProvider(
    rectProvider: () -> Rect?,
    density: androidx.compose.ui.unit.Density,
    preferAbove: Boolean = false,
): PopupPositionProvider = object : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowBounds: IntRect,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
        popupMargin: IntRect,
        alignment: PopupPositionProvider.Align,
    ): IntOffset {
        val r = rectProvider()
        val leftLimit = windowBounds.left + with(density) { 12.dp.roundToPx() }
        val rightLimit = windowBounds.right - with(density) { 12.dp.roundToPx() }
        val topLimit = windowBounds.top
        val bottomLimit = windowBounds.bottom - with(density) { 12.dp.roundToPx() }
        val marginPx = with(density) { 6.dp.roundToPx() }

        val desiredX = when {
            r == null -> anchorBounds.left
            else -> r.right.roundToInt() - popupContentSize.width
        }
        val minX = leftLimit
        val maxX = (rightLimit - popupContentSize.width).coerceAtLeast(minX)
        val x = desiredX.coerceIn(minX, maxX)

        val belowY = if (r != null) r.bottom.roundToInt() + marginPx else anchorBounds.bottom + marginPx
        val aboveY = (if (r != null) r.top.roundToInt() else anchorBounds.top) - popupContentSize.height - marginPx
        val y = if (preferAbove) {
            when {
                aboveY >= topLimit -> aboveY
                belowY + popupContentSize.height <= bottomLimit -> belowY
                else -> topLimit
            }
        } else {
            when {
                belowY + popupContentSize.height <= bottomLimit -> belowY
                aboveY >= topLimit -> aboveY
                else -> (bottomLimit - popupContentSize.height).coerceAtLeast(topLimit)
            }
        }
        return IntOffset(x, y)
    }

    override fun getMargins(): PaddingValues = PaddingValues(0.dp)
}

@Composable
fun CouiAnchorMenuPopup(
    anchor: GlassPopupAnchor,
    show: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    preferAbove: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    WindowListPopup(
        show = show,
        popupPositionProvider = remember(density, preferAbove) { anchorPositionProvider({ anchor.bounds }, density, preferAbove) },
        onDismissRequest = onDismiss,
        maxHeight = 420.dp,
        minWidth = 200.dp,
        popupModifier = modifier,
    ) {
        ListPopupColumn {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun GlassTransformPopup(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop? = null,
    anchorContent: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    CouiAnchorMenuPopup(anchor = anchor, show = show, onDismiss = onDismissRequest, content = content)
}

@Composable
fun GlassPopupItem(
    text: String,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (enabled) COUITheme.colorScheme.labelPrimary else COUITheme.colorScheme.labelTertiary,
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = if (enabled) COUITheme.colorScheme.labelPrimary else COUITheme.colorScheme.labelTertiary,
            style = COUITheme.textStyles.bodyL,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = COUIIcons.Ok,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = COUITheme.colorScheme.primaryText,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom sheet bridge backed by COUI WindowBottomSheet
// ---------------------------------------------------------------------------

@Composable
fun GlassBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    progressiveBlur: Boolean = false,
    scrollOffset: (() -> Float)? = null,
    onDismissFinished: (() -> Unit)? = null,
    title: String? = null,
    startAction: @Composable (() -> Unit)? = null,
    endAction: @Composable (() -> Unit)? = null,
    headerBottomContent: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = BottomSheetDefaults.cornerRadius,
    insideMargin: DpSize = DpSize(20.dp, 12.dp),
    sheetMaxWidth: Dp = BottomSheetDefaults.maxWidth,
    outsideMargin: DpSize = BottomSheetDefaults.outsideMargin,
    defaultWindowInsetsPadding: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    WindowBottomSheet(
        show = show,
        modifier = modifier,
        title = title,
        startAction = startAction,
        endAction = endAction,
        cornerRadius = cornerRadius,
        sheetMaxWidth = sheetMaxWidth,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                headerBottomContent?.invoke()
                content(PaddingValues(0.dp))
            }
        },
    )
}


@Composable
fun SearchClearButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier, material = false) {
        Icon(
            imageVector = COUIIcons.Close,
            contentDescription = "清除",
            tint = COUITheme.colorScheme.labelTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}
