package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.NavigationRail
import io.github.suqi8.coui.kmp.basic.NavigationRailItem
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.ChevronBackward
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward
import io.github.suqi8.coui.kmp.icon.extended.FavoritesFill
import io.github.suqi8.coui.kmp.icon.extended.Home
import io.github.suqi8.coui.kmp.icon.extended.Search
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.icon.extended.Recent
import io.github.suqi8.coui.kmp.icon.extended.GridView
import io.github.suqi8.coui.kmp.icon.extended.ListView
import moe.melody.music.ui.coui.GlassNavigationRailState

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
    val mainTabs = listOf(
        Triple(COUIIcons.Home, "首页", 0),
        Triple(COUIIcons.GridView, "曲库", 1),
        Triple(COUIIcons.Recent, "记录", 2),
        Triple(COUIIcons.Settings, "设置", 3),
    )
    NavigationRail(
        modifier = modifier,
        defaultWindowInsetsPadding = true,
        header = {
            Box(contentAlignment = Alignment.Center) {
                IconButton(onClick = { state.expanded = !state.expanded }) {
                    Icon(
                        imageVector = if (!state.expanded) COUIIcons.ChevronForward else COUIIcons.ChevronBackward,
                        contentDescription = if (!state.expanded) "展开导航" else "收起导航",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    ) {
        mainTabs.forEach { (icon, label, index) ->
            NavigationRailItem(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                icon = icon,
                label = label,
            )
        }
        NavigationRailItem(selected = false, onClick = onOpenSearch, icon = COUIIcons.Search, label = "搜索")
        NavigationRailItem(selected = false, onClick = onOpenFavorites, icon = COUIIcons.FavoritesFill, label = "收藏")
        NavigationRailItem(selected = false, onClick = onOpenPlaylist, icon = COUIIcons.ListView, label = "歌单")
    }
}
