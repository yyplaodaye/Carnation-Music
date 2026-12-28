package moe.melody.music.ui.coui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator as CouiInfiniteProgressIndicator
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.TooltipBox as CouiTooltipBox
import io.github.suqi8.coui.kmp.basic.TooltipState
import io.github.suqi8.coui.kmp.basic.TopAppBarState
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop as couiRememberLayerBackdrop
import io.github.suqi8.coui.kmp.preference.WindowDropdownPreference
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.NavigationRail
import io.github.suqi8.coui.kmp.basic.NavigationRailItem
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.window.WindowListPopup
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.utils.overScrollVertical as couiOverScrollVertical
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.Colors
import io.github.suqi8.coui.kmp.theme.TextStyles
import io.github.suqi8.coui.kmp.window.WindowDialog

// --- Theme bridge ---
object MiuixTheme {
    val colorScheme: Colors
        @Composable get() = COUITheme.colorScheme
    val textStyles: TextStyles
        @Composable get() = COUITheme.textStyles
}

// --- Scroll & overscroll bridges ---
@Composable
fun MiuixScrollBehavior(): ScrollBehavior = io.github.suqi8.coui.kmp.basic.COUIScrollBehavior()

object TopAppBarDefaults {
    val CollapsedHeight: Dp get() = io.github.suqi8.coui.kmp.basic.TopAppBarDefaults.CollapsedHeight
    val TitleControlSpacing: Dp = 12.dp
    val TitlePadding: Dp = 16.dp
}

private val overscrollMap = java.util.WeakHashMap<TopAppBarState, Float>()
var TopAppBarState.overscrollOffset: Float
    get() = overscrollMap[this] ?: 0f
    set(value) { overscrollMap[this] = value }

fun Modifier.overScrollVertical(
    nestedScrollToParent: Boolean = true,
    isEnabled: () -> Boolean = { true },
    onOffsetChanged: ((Float) -> Unit)? = null,
): Modifier = this.couiOverScrollVertical(nestedScrollToParent, isEnabled)

// --- Popup / layout compatibility ---
@Composable
fun PopupLayout(
    visible: State<Boolean>,
    enableWindowDim: Boolean = false,
    enableBackHandler: Boolean = true,
    enterTransition: EnterTransition = EnterTransition.None,
    exitTransition: ExitTransition = ExitTransition.None,
    renderInRootScaffold: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (visible.value) content()
}

class DialogMotion {
    companion object {
        val Default: DialogMotion = DialogMotion()
    }
}
@Composable
fun rememberLayerBackdrop(
    graphicsLayer: Any? = null,
    backgroundColor: Color = Color.Unspecified,
    onDrawUnderlay: (androidx.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit)? = null,
): io.github.suqi8.coui.kmp.blur.LayerBackdrop {
    return io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop(
        backgroundColor = backgroundColor,
        onDraw = onDrawUnderlay ?: { drawContent() },
    )
}

@Composable
fun InfiniteProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = COUITheme.colorScheme.labelPrimary,
    size: Dp = 20.dp,
    strokeWidth: Dp = 2.dp,
    orbitingDotSize: Dp? = null,
) {
    CouiInfiniteProgressIndicator(modifier = modifier, color = color, size = size, strokeWidth = strokeWidth)
}

// --- Tooltip bridge ---
@Composable
fun TooltipBox(
    positionProvider: Any? = null,
    tooltip: @Composable io.github.suqi8.coui.kmp.basic.TooltipScope.() -> Unit,
    state: TooltipState,
    modifier: Modifier = Modifier,
    focusable: Boolean = true,
    content: @Composable () -> Unit,
) {
    CouiTooltipBox(state = state, tooltip = tooltip, modifier = modifier, content = content)
}
@Composable
fun RichTooltip(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .background(COUITheme.colorScheme.cardBackground, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        content()
    }
}

class TooltipColorsBridge(val contentColor: Color)

object TooltipDefaults {
    val SpacingBetweenTooltipAndAnchor: Dp = 8.dp
    @Composable
    fun richTooltipColors(): TooltipColorsBridge = TooltipColorsBridge(COUITheme.colorScheme.labelPrimary)
}

// --- Dialog overlay bridge backed by COUI WindowDialog ---
@Composable
fun OverlayDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    title: String? = null,
    titleColor: Color? = null,
    summary: String? = null,
    summaryColor: Color? = null,
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    outsideMargin: DpSize = DpSize(24.dp, 24.dp),
    insideMargin: DpSize = DpSize(24.dp, 20.dp),
    defaultWindowInsetsPadding: Boolean = true,
    renderInRootScaffold: Boolean = true,
    maxWidth: Dp = 560.dp,
    largeScreen: Boolean? = null,
    cornerRadius: Dp? = null,
    dimColor: Any? = null,
    motion: Any? = null,
    surface: Any? = null,
    content: @Composable () -> Unit,
) {
    io.github.suqi8.coui.kmp.window.WindowDialog(
        show = show,
        modifier = modifier,
        backgroundColor = backgroundColor ?: DialogDefaults.backgroundColor(),
        title = title,
        titleColor = titleColor ?: COUITheme.colorScheme.labelPrimary,
        summary = summary,
        summaryColor = summaryColor ?: COUITheme.colorScheme.labelSecondary,
        enableWindowDim = enableWindowDim,
        onDismissRequest = { onDismissRequest?.invoke() },
        onDismissFinished = { onDismissFinished?.invoke() },
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        maxWidth = maxWidth,
        cornerRadius = cornerRadius,
        customContent = { Box(modifier = Modifier.fillMaxWidth()) { content() } },
        content = {},
    )
}

fun glassDialogSurface(
    backdrop: Any? = null,
    material: Any? = null,
    stroke: Any? = null,
    containerColor: Color? = null,
): Modifier = Modifier
object GlassDialogDefaults {
    fun material(): GlassMaterial = GlassMaterial()
    fun stroke(): EdgeStroke? = null
    @Composable fun containerColor(): Color = DialogDefaults.backgroundColor()
    val ScrimColor: Color = Color(0x66000000)
}

enum class GlassDialogButtonRole { Normal, Destructive }

@Composable
fun GlassDialogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            color = if (role == GlassDialogButtonRole.Destructive) COUITheme.colorScheme.cardBackground else COUITheme.colorScheme.primary,
            contentColor = if (role == GlassDialogButtonRole.Destructive) COUITheme.colorScheme.error else COUITheme.colorScheme.labelOnColor,
        ),
        content = content,
    )
}

// --- Material placeholders (visual skin handled by COUI surfaces) ---
class EdgeStroke

object GlassEdgeStrokes {
    val forTheme: EdgeStroke? = null
    val SmallLight: EdgeStroke? = null
    val SmallDark: EdgeStroke? = null
}

enum class GlassColorBlendMode { SrcOver }

class GlassColorLayer(val fill: Color, val mode: GlassColorBlendMode = GlassColorBlendMode.SrcOver)

class GlassMaterial(
    val blurRadius: Dp = 20.dp,
    val first: GlassColorLayer = GlassColorLayer(Color.Transparent),
)

object GlassMaterials {
    val dialogGlass: GlassMaterial = GlassMaterial()
}
class GlassShape(
    val topStart: Any = 0.dp,
    val topEnd: Any = 0.dp,
    val bottomEnd: Any = 0.dp,
    val bottomStart: Any = 0.dp,
    val smoothing: Float = 1f,
) : Shape {
    private fun cs(v: Any): androidx.compose.foundation.shape.CornerSize = when (v) {
        is androidx.compose.foundation.shape.CornerSize -> v
        is Dp -> androidx.compose.foundation.shape.CornerSize(v)
        else -> androidx.compose.foundation.shape.CornerSize(0.dp)
    }
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val rr = RoundedCornerShape(cs(topStart), cs(topEnd), cs(bottomEnd), cs(bottomStart))
        return rr.createOutline(size, layoutDirection, density)
    }
}

fun Modifier.glass(
    backdrop: Any? = null,
    shape: Any? = null,
    material: Any? = null,
    stroke: Any? = null,
    shading: Boolean = false,
): Modifier = this

fun Modifier.glassPanel(
    backdrop: Any? = null,
    shape: Any? = null,
    alpha: Float = 1f,
    material: Any? = null,
    stroke: Any? = null,
    shadow: Any? = null,
    shading: Boolean = false,
    fallback: Modifier = Modifier,
): Modifier = this.then(fallback)

fun Modifier.glassShadow(shape: Any? = null, shadow: Any? = null, alpha: Any? = null): Modifier = this

// --- Card bridge ---
object GlassCardDefaults {
    val CornerRadius: Dp get() = io.github.suqi8.coui.kmp.basic.CardDefaults.CornerRadius
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Card(modifier = modifier) { content(PaddingValues(0.dp)) }
}

// --- Dropdown / popup bridges ---
object GlassNavigationBarDefaults {
    fun material(): GlassMaterial = GlassMaterial()
    fun stroke(): EdgeStroke? = null
}

object GlassFloatingActionButtonDefaults {
    val CornerRadius: Dp = 50.dp
    val Size: Dp = 56.dp
}

data class GlassPopupSizing(val maxHeight: Dp? = null)

object GlassPopupDefaults {
    val DividerPaddingHorizontal: Dp = 16.dp
    val DividerPaddingVertical: Dp = 8.dp
    val DividerThickness: Dp = 0.5.dp
    val ItemIconGap: Dp = 12.dp
    val ItemTickSize: Dp = 20.dp
    val ItemMinHeight: Dp = 48.dp
    val ContentPaddingVertical: Dp = 8.dp
}
object GlassSearchOverlayDefaults {
    val BarHeight: Dp = 52.dp
    val VerticalPadding: Dp = 8.dp
    fun stroke(): EdgeStroke? = null
}

@Composable
fun GlassDropdownPopup(
    show: Boolean,
    onDismissRequest: (() -> Unit)? = null,
    anchorBounds: Rect,
    backdrop: Backdrop? = null,
    sizing: GlassPopupSizing = GlassPopupSizing(),
    modifier: Modifier = Modifier,
    preferAbove: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val provider = remember(density, anchorBounds, preferAbove) {
        anchorPositionProvider({ anchorBounds }, density, preferAbove = preferAbove)
    }
    WindowListPopup(
        show = show,
        popupPositionProvider = provider,
        onDismissRequest = { onDismissRequest?.invoke() },
        popupModifier = modifier,
        maxHeight = sizing.maxHeight,
        content = { ListPopupColumn(content = content) },
    )
}

@Composable
fun GlassDropdownPreference(
    onSelectedIndexChange: (Int) -> Unit,
    items: List<String>,
    selectedIndex: Int,
    title: String,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    WindowDropdownPreference(
        onSelectedIndexChange = onSelectedIndexChange,
        items = items,
        selectedIndex = selectedIndex,
        title = title,
        modifier = modifier,
        enabled = enabled,
        summary = summary,
        startAction = startAction?.let { sa -> @Composable { sa() } },
        onExpandedChange = onExpandedChange,
    )
}

@Composable
fun GlassIconDropdownMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop? = null,
    anchorContent: (@Composable () -> Unit)? = null,
    entries: List<DropdownEntry>,
    collapseOnSelection: Boolean = true,
) {
    anchorContent?.invoke()
    CouiAnchorMenuPopup(anchor = anchor, show = show, onDismiss = onDismissRequest) {
        entries.forEach { entry ->
            entry.items.forEachIndexed { idx, item ->
                DropdownImpl(
                    item = item,
                    optionSize = entry.items.size,
                    isSelected = item.selected,
                    index = idx,
                    enabled = item.enabled,
                    onSelectedIndexChange = {
                        onDismissRequest()
                        item.onClick?.invoke()
                    },
                )
            }
        }
    }
}

// --- Navigation bridges (pure COUI native items) ---
data class GlassNavigationItem(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: Any,
    val contentDescription: String? = null,
)

@Composable
fun GlassFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    material: Any? = null,
    stroke: Any? = null,
    fill: Color? = null,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        material = false,
        backgroundColor = fill ?: COUITheme.colorScheme.cardBackground,
        content = content,
    )
}

@Composable
fun GlassNavigationBar(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    defaultWindowInsetsPadding: Boolean = false,
    height: Dp = 64.dp,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    FloatingNavigationBar(
        modifier = modifier.height(height),
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        expansionVisible = trailingAction != null,
        expansion = trailingAction,
    ) {
        items.forEachIndexed { index, item ->
            FloatingNavigationBarItem(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                icon = item.icon,
                label = item.label.toString(),
            )
        }
    }
}

@Composable
fun GlassNavigationRail(
    items: List<GlassNavigationItem>,
    secondaryItems: List<GlassNavigationItem> = emptyList(),
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = null,
    state: GlassNavigationRailState,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier,
        defaultWindowInsetsPadding = false,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            items.forEachIndexed { index, item ->
                NavigationRailItem(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    icon = item.icon,
                    label = item.label.toString(),
                )
            }
            secondaryItems.forEachIndexed { index, item ->
                val globalIndex = items.size + index
                NavigationRailItem(
                    selected = globalIndex == selectedIndex,
                    onClick = { onSelect(globalIndex) },
                    icon = item.icon,
                    label = item.label.toString(),
                )
            }
        }
    }
}


@Composable
fun VerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    width: Dp? = null,
    steps: Int = 0,
    hapticEffect: io.github.suqi8.coui.kmp.basic.SliderDefaults.SliderHapticEffect = io.github.suqi8.coui.kmp.basic.SliderDefaults.SliderHapticEffect.Step,
    colors: io.github.suqi8.coui.kmp.basic.SliderColors = io.github.suqi8.coui.kmp.basic.SliderDefaults.sliderColors(),
    onValueChangeFinished: (() -> Unit)? = null,
) {
    io.github.suqi8.coui.kmp.basic.VerticalSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = if (width != null) modifier.then(Modifier.width(width)) else modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        hapticEffect = hapticEffect,
    )
}
