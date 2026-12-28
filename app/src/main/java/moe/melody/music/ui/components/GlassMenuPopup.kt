package moe.melody.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.suqi8.coui.kmp.basic.DropdownGroupDivider
import io.github.suqi8.coui.kmp.basic.DropdownHeaderItem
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
    val alert: Boolean = label.startsWith("删除"),
    val onClick: () -> Unit = {},
)

internal data class GlassMenuSection(val options: List<GlassMenuOption>)

@Composable
internal fun GlassMenuPopup(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop? = null,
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
    backdrop: Backdrop? = null,
    onDismiss: () -> Unit,
    sections: List<GlassMenuSection>,
) {
    CouiAnchorMenuPopup(anchor = anchor, show = expanded, onDismiss = onDismiss) {
        RenderMenuSections(sections)
    }
}

@Composable
private fun RenderMenuSections(sections: List<GlassMenuSection>) {
    val nonEmpty = sections.filter { it.options.isNotEmpty() }
    val totalItems = nonEmpty.sumOf { it.options.size }
    val showDividers = totalItems >= 3 && nonEmpty.size > 1

    nonEmpty.forEachIndexed { sectionIndex, section ->
        val hasAnyIcon = section.options.any { it.icon != null }
        section.options.forEach { option ->
            if (option.submenu.isNotEmpty()) {
                DropdownHeaderItem(option.label)
                option.submenu.forEach { sub ->
                    sub.options.forEach { subOption ->
                        GlassPopupItem(
                            text = subOption.label,
                            icon = subOption.icon,
                            selected = subOption.selected,
                            alert = subOption.alert,
                            reserveIconSlot = sub.options.any { it.icon != null },
                            onClick = subOption.onClick,
                        )
                    }
                }
            } else {
                GlassPopupItem(
                    text = option.label,
                    icon = option.icon,
                    selected = option.selected,
                    alert = option.alert,
                    reserveIconSlot = hasAnyIcon,
                    onClick = option.onClick,
                )
            }
        }
        if (showDividers && sectionIndex < nonEmpty.lastIndex) {
            DropdownGroupDivider()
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
