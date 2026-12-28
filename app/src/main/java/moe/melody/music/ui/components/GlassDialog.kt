package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowDialog

/**
 * COUI dialog built on [WindowDialog] with COUI's native slot contract:
 * body content goes to `customContent` (with horizontal inside margins) and action buttons
 * render in `content` via COUI's native [DialogButtonBar] (own 16dp margins, auto row/stack layout,
 * recommended primary button, and error-text neutral button for destructive actions).
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    show: Boolean,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    enableWindowDim: Boolean = true,
    defaultWindowInsetsPadding: Boolean = true,
    renderInRootScaffold: Boolean = true,
    largeScreen: Boolean? = null,
    title: String? = null,
    titleColor: Color = DialogDefaults.titleColor(),
    summary: String? = null,
    summaryColor: Color = DialogDefaults.summaryColor(),
    cornerRadius: Dp? = null,
    maxWidth: Dp = DialogDefaults.MaxWidth,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    containerColor: Color = DialogDefaults.backgroundColor(),
    dimColor: Color = Color(0x66000000),
    onDismissFinished: (() -> Unit)? = null,
    negativeText: String? = null,
    onNegative: (() -> Unit)? = null,
    negativeEnabled: Boolean = true,
    positiveText: String? = null,
    onPositive: (() -> Unit)? = null,
    positiveEnabled: Boolean = true,
    positiveRecommended: Boolean = true,
    neutralText: String? = null,
    onNeutral: (() -> Unit)? = null,
    neutralEnabled: Boolean = true,
    hasBodyContent: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    val hasButtons = negativeText != null || positiveText != null || neutralText != null
    val showCustomBody = hasBodyContent || !hasButtons

    val negAction = negativeText?.let {
        DialogButtonBarAction(
            text = it,
            enabled = negativeEnabled,
            onClick = onNegative ?: onDismissRequest,
        )
    }
    val posAction = positiveText?.let {
        DialogButtonBarAction(
            text = it,
            enabled = positiveEnabled,
            recommended = positiveRecommended,
            onClick = onPositive ?: onDismissRequest,
        )
    }
    val neuAction = neutralText?.let {
        DialogButtonBarAction(
            text = it,
            enabled = neutralEnabled,
            onClick = onNeutral ?: onDismissRequest,
        )
    }

    WindowDialog(
        show = show,
        modifier = modifier,
        title = title,
        titleColor = titleColor,
        summary = summary,
        summaryColor = summaryColor,
        backgroundColor = containerColor,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        maxWidth = maxWidth,
        largeScreen = largeScreen,
        cornerRadius = cornerRadius,
        customContent = if (showCustomBody) {
            {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = insideMargin.width),
                ) {
                    content()
                }
            }
        } else {
            null
        },
        content = if (hasButtons) {
            {
                DialogButtonBar(
                    negative = negAction,
                    positive = posAction,
                    neutral = neuAction,
                )
            }
        } else {
            {}
        },
    )
}

enum class GlassDialogButtonRole {
    Normal,
    Destructive,
}

@Composable
fun GlassDialogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = when (role) {
        GlassDialogButtonRole.Normal -> ButtonDefaults.buttonColors()
        GlassDialogButtonRole.Destructive -> ButtonDefaults.buttonColors(
            color = COUITheme.colorScheme.dialogButton,
            contentColor = COUITheme.colorScheme.error,
        )
    }
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        content = content,
    )
}
