package moe.melody.music.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Music
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowListPopup
import moe.melody.music.music.MusicFreePluginStore
import moe.melody.music.music.MusicLibrary
import moe.melody.music.ui.coui.GlassPopupItem
import moe.melody.music.ui.coui.anchorPositionProvider

internal val SearchSourceFabReserve: Dp = 68.dp

@Composable
internal fun SearchSourceButton(
    backdrop: Backdrop?,
    onClick: () -> Unit,
    onBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plugins by MusicFreePluginStore.plugins.collectAsState()
    if (remember(plugins) { plugins.none { it.enabled } }) return
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(56.dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .clip(CircleShape)
            .background(COUITheme.colorScheme.cardBackground),
        backgroundColor = COUITheme.colorScheme.cardBackground,
    ) {
        Icon(
            imageVector = COUIIcons.Music,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = COUITheme.colorScheme.labelPrimary,
        )
    }
}

@Composable
internal fun BoxScope.SearchSourceMenu(
    show: Boolean,
    anchorBounds: Rect,
    backdrop: Backdrop? = null,
    onDismiss: () -> Unit,
) {
    val plugins by MusicFreePluginStore.plugins.collectAsState()
    val settings by MusicLibrary.settings.collectAsState()

    val enabled = remember(plugins) { MusicFreePluginStore.enabledPlugins() }
    if (enabled.isEmpty()) return
    val currentId = settings.searchPluginId.takeIf { id -> enabled.any { it.id == id } }.orEmpty()

    val density = LocalDensity.current
    WindowListPopup(
        show = show,
        popupPositionProvider = remember(anchorBounds, density) {
            anchorPositionProvider({ anchorBounds }, density, preferAbove = true)
        },
        onDismissRequest = onDismiss,
        maxHeight = 320.dp,
        minWidth = 200.dp,
    ) {
        ListPopupColumn {
            enabled.forEach { plugin ->
                GlassPopupItem(
                    text = plugin.displayName,
                    selected = plugin.id == currentId,
                    onClick = {
                        MusicLibrary.setSearchPluginId(plugin.id)
                        onDismiss()
                    },
                )
            }
        }
    }
}
