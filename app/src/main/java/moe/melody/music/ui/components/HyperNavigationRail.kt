package moe.melody.music.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.blur.Backdrop
import moe.melody.music.ui.coui.GlassNavigationItem
import moe.melody.music.ui.coui.GlassNavigationRail
import moe.melody.music.ui.coui.GlassNavigationRailState
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Search
import io.github.suqi8.coui.kmp.icon.extended.ListView
import io.github.suqi8.coui.kmp.icon.extended.FavoritesFill
import io.github.suqi8.coui.kmp.icon.extended.GridView
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.icon.extended.Recent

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
    val tabs = remember(melodyIcon) {
        listOf(
            melodyIcon to "首页",
            COUIIcons.GridView to "曲库",
            COUIIcons.Recent to "记录",
            COUIIcons.Settings to "设置",
            COUIIcons.Search to "搜索",
        )
    }
    val secondary = remember {
        listOf(
            COUIIcons.FavoritesFill to "收藏",
            COUIIcons.ListView to "歌单",
        )
    }
    val items = remember(tabs) {
        tabs.map { (icon, label) -> GlassNavigationItem(icon = icon, label = label) }
    }
    val secondaryItems = remember(secondary) {
        secondary.map { (icon, label) -> GlassNavigationItem(icon = icon, label = label) }
    }
    GlassNavigationRail(
        items = items,
        secondaryItems = secondaryItems,
        selectedIndex = selectedTab,
        onSelect = { index ->
            when {
                index < TAB_COUNT -> onTabSelected(index)
                index == TAB_COUNT -> onOpenSearch()
                index == TAB_COUNT + 1 -> onOpenFavorites()
                else -> onOpenPlaylist()
            }
        },
        backdrop = backdrop,
        state = state,
        modifier = modifier
            .windowInsetsPadding(
                WindowInsets.statusBarsIgnoringVisibility.only(WindowInsetsSides.Top),
            )
            .consumeWindowInsets(
                WindowInsets.statusBars.only(WindowInsetsSides.Top),
            ),
    )
}
