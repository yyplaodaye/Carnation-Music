package moe.melody.music.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.blur.Backdrop
import kotlinx.coroutines.delay
import moe.melody.music.ui.coui.CouiAnchorMenuPopup
import moe.melody.music.ui.coui.GlassPopupAnchor
import moe.melody.music.ui.coui.GlassPopupItem

internal data class GlassMenuEntry(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

internal data class GlassMenuOption(
    val label: String,
    val icon: ImageVector? = null,
    val selected: Boolean = false,
    val submenu: List<GlassMenuSection> = emptyList(),
    val onClick: () -> Unit = {},
)

internal data class GlassMenuSection(val options: List<GlassMenuOption>)

@Composable
internal fun GlassMenuPopup(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    items: List<GlassMenuEntry>,
) {
    CouiAnchorMenuPopup(anchor = anchor, show = expanded, onDismiss = onDismiss) {
        items.forEach { item ->
            GlassPopupItem(text = item.label, icon = item.icon, onClick = item.onClick)
        }
    }
}

@Composable
internal fun GlassMenuSectionsPopup(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    sections: List<GlassMenuSection>,
) {
    CouiAnchorMenuPopup(anchor = anchor, show = expanded, onDismiss = onDismiss) {
        RenderMenuSections(sections)
    }
}

@Composable
private fun ColumnScope.RenderMenuSections(sections: List<GlassMenuSection>) {
    sections.forEachIndexed { index, section ->
        section.options.forEach { option ->
            if (option.submenu.isNotEmpty()) {
                SmallTitle(
                    text = option.label,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    insideMargin = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                )
                option.submenu.forEach { sub ->
                    sub.options.forEach { subOption ->
                        GlassPopupItem(
                            text = subOption.label,
                            icon = subOption.icon,
                            selected = subOption.selected,
                            onClick = subOption.onClick,
                        )
                    }
                }
            } else {
                GlassPopupItem(
                    text = option.label,
                    icon = option.icon,
                    selected = option.selected,
                    onClick = option.onClick,
                )
            }
        }
        if (index < sections.lastIndex) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun rememberPopupMounted(
    expanded: Boolean,
    exitMs: Long = 320L,
): MutableState<Boolean> {
    val mounted = remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            mounted.value = true
        } else if (mounted.value) {
            delay(exitMs)
            mounted.value = false
        }
    }
    return mounted
}
