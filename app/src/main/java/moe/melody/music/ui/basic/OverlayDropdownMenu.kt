package moe.melody.music.ui.basic

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.preference.WindowDropdownPreference

@Composable
fun OverlayDropdownMenu(
    entry: DropdownEntry,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    backdrop: Backdrop? = null,
    startAction: @Composable (() -> Unit)? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    OverlayDropdownMenu(
        entries = listOf(entry),
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        backdrop = backdrop,
        startAction = startAction,
        onExpandedChange = onExpandedChange,
    )
}

@Composable
fun OverlayDropdownMenu(
    entries: List<DropdownEntry>,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    backdrop: Backdrop? = null,
    startAction: @Composable (() -> Unit)? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    WindowDropdownPreference(
        entries = entries,
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        startAction = startAction,
        onExpandedChange = onExpandedChange,
    )
}
