package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import moe.melody.music.ui.effects.coui.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.coui.rememberPopupBackdrop
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.blur.Backdrop
import moe.melody.music.ui.components.GlassDialogButton
import moe.melody.music.ui.components.GlassDialogButtonRole
import io.github.suqi8.coui.kmp.theme.COUITheme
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
    val scheme = COUITheme.colorScheme
    val haptic = LocalHapticFeedback.current

    GlassDialog(show = show,
        onDismissRequest = onDismiss,
        backdrop = backdrop?.takeIf { LocalAdvancedMaterialEnabled.current },
        title = title,
        summary = summary,
        onDismissFinished = onDismissFinished
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassDialogButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    val action = onCancel
                    if (action != null) action() else onDismiss()
                },
                modifier = Modifier.weight(1f),
                role = if (cancelDestructive) {
                    GlassDialogButtonRole.Destructive
                } else {
                    GlassDialogButtonRole.Normal
                },
            ) {
                Text(cancelText, style = COUITheme.textStyles.buttonL)
            }
            if (destructive) {
                GlassDialogButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                ) {
                    Text(confirmText, style = COUITheme.textStyles.buttonL)
                }
            } else {
                TextButton(
                    text = confirmText,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        color = scheme.error,
                        disabledColor = scheme.error,
                        textColor = Color.White,
                        disabledTextColor = Color.White,
                    ),
                )
            }
        }
    }
}
