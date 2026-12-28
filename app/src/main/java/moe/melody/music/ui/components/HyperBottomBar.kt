package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.GridView
import io.github.suqi8.coui.kmp.icon.extended.Home
import io.github.suqi8.coui.kmp.icon.extended.Recent
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.ui.utils.BottomDockInset

@Composable
fun HyperBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onExpandCollapsed: () -> Unit,
    hyperBackdrop: Backdrop?,
    widthFraction: Float,
    width: Dp?,
    expandedWidth: Dp?,
    collapse: Float,
    offsetX: Dp,
    offsetY: () -> Float,
    collapsed: Boolean,
    presence: Float,
    modifier: Modifier = Modifier,
    expansionVisible: Boolean = false,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val items = listOf(
        Triple(COUIIcons.Home, "首页", 0),
        Triple(COUIIcons.GridView, "曲库", 1),
        Triple(COUIIcons.Recent, "记录", 2),
        Triple(COUIIcons.Settings, "设置", 3),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = BottomDockInset)
            .graphicsLayer {
                translationY = offsetY()
                alpha = presence.coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        FloatingNavigationBar(
            modifier = Modifier.fillMaxWidth(),
            visible = presence > 0.05f,
            expansionVisible = expansionVisible && trailingAction != null,
            materialEffect = false,
            defaultWindowInsetsPadding = false,
            showDivider = false,
            color = COUITheme.colorScheme.cardBackground,
            horizontalAlignment = Alignment.CenterHorizontally,
            horizontalOutSidePadding = 16.dp,
            expansion = trailingAction,
        ) {
            items.forEach { (icon, label, index) ->
                FloatingNavigationBarItem(
                    selected = selectedTab == index,
                    onClick = {
                        if (collapsed) onExpandCollapsed() else onTabSelected(index)
                    },
                    icon = icon,
                    label = label,
                )
            }
        }
    }
}
