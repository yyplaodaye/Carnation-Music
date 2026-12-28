package moe.melody.music.ui.components

import androidx.compose.runtime.Composable
import io.github.suqi8.coui.kmp.blur.Backdrop
import moe.melody.music.ui.effects.coui.rememberPopupBackdrop
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

@Composable
fun ConfirmDialog(
    show: Boolean,
    title: String,
    summary: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = "删除",

    destructive: Boolean = false,

    backdrop: Backdrop? = rememberPopupBackdrop(),

    cancelText: String = "取消",

    cancelDestructive: Boolean = false,

    onCancel: (() -> Unit)? = null,

    onDismissFinished: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val cancelAction: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        val action = onCancel
        if (action != null) action() else onDismiss()
    }
    val confirmAction: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        onConfirm()
    }

    when {
        cancelDestructive -> GlassDialog(
            show = show,
            onDismissRequest = onDismiss,
            backdrop = backdrop,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            negativeText = confirmText,
            onNegative = confirmAction,
            neutralText = cancelText,
            onNeutral = cancelAction,
        )
        destructive -> GlassDialog(
            show = show,
            onDismissRequest = onDismiss,
            backdrop = backdrop,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            negativeText = cancelText,
            onNegative = cancelAction,
            neutralText = confirmText,
            onNeutral = confirmAction,
        )
        else -> GlassDialog(
            show = show,
            onDismissRequest = onDismiss,
            backdrop = backdrop,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            negativeText = cancelText,
            onNegative = cancelAction,
            positiveText = confirmText,
            onPositive = confirmAction,
            positiveRecommended = true,
        )
    }
}
