package moe.melody.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.ChevronBackward
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward
import io.github.suqi8.coui.kmp.icon.extended.FavoritesFill
import io.github.suqi8.coui.kmp.icon.extended.GridView
import io.github.suqi8.coui.kmp.icon.extended.ListView
import io.github.suqi8.coui.kmp.icon.extended.Recent
import io.github.suqi8.coui.kmp.icon.extended.Search
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import moe.melody.music.ui.coui.GlassNavigationRailDefaults
import moe.melody.music.ui.coui.GlassNavigationRailState

private const val TAB_COUNT = 4

@Composable
internal fun HyperNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: () -> Unit,
    onOpenSearch: () -> Unit,
    state: GlassNavigationRailState,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val melodyIcon = rememberMelodyLogoVector()
    val mainTabs = remember(melodyIcon) {
        listOf(
            melodyIcon to "首页",
            COUIIcons.GridView to "曲库",
            COUIIcons.Recent to "记录",
            COUIIcons.Settings to "设置",
        )
    }
    val searchItem = COUIIcons.Search to "搜索"
    val secondary = listOf(
        (COUIIcons.FavoritesFill to "收藏") to onOpenFavorites,
        (COUIIcons.ListView to "歌单") to onOpenPlaylist,
    )
    val progress = state.progress.coerceIn(0f, 1f)
    val panelWidth = 68.dp + (GlassNavigationRailDefaults.ExpandedWidth - 68.dp) * progress
    val showLabels = progress > 0.6f

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(GlassNavigationRailDefaults.Margin)
            .width(panelWidth)
            .clip(RoundedCornerShape(28.dp))
            .background(COUITheme.colorScheme.backgroundWithCard)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (showLabels) Alignment.CenterStart else Alignment.Center) {
            IconButton(onClick = { state.expanded = !state.expanded }) {
                Icon(
                    imageVector = if (state.expanded) COUIIcons.ChevronBackward else COUIIcons.ChevronForward,
                    contentDescription = if (state.expanded) "收起导航" else "展开导航",
                    tint = COUITheme.colorScheme.labelSecondary,
                )
            }
        }

        mainTabs.forEachIndexed { index, pair ->
            val (icon, label) = pair
            RailRow(
                icon = icon,
                label = label,
                selected = selectedTab == index,
                showLabel = showLabels,
                onClick = { onTabSelected(index) },
            )
        }
        RailRow(
            icon = searchItem.first,
            label = searchItem.second,
            selected = false,
            showLabel = showLabels,
            onClick = onOpenSearch,
        )
        Spacer(Modifier.weight(1f, fill = false))
        HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
        secondary.forEach { (pair, action) ->
            RailRow(
                icon = pair.first,
                label = pair.second,
                selected = false,
                showLabel = showLabels,
                onClick = action,
            )
        }
    }
}

@Composable
private fun RailRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (selected) COUITheme.colorScheme.primaryText else COUITheme.colorScheme.labelPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) COUITheme.colorScheme.secondaryButton else COUITheme.colorScheme.backgroundWithCard)
            .clickable(onClick = onClick)
            .padding(horizontal = if (showLabel) 14.dp else 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (showLabel) Arrangement.Start else Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(24.dp), tint = tint)
        if (showLabel) {
            Spacer(Modifier.width(12.dp))
            Text(text = label, color = tint, style = COUITheme.textStyles.bodyL)
        }
    }
}
