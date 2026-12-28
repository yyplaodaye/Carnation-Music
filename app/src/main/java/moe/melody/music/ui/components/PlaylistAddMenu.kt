package moe.melody.music.ui.components
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.ui.effects.coui.LocalAdvancedMaterialEnabled
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import moe.melody.music.ui.basic.AutoFocusImeEffect
import moe.melody.music.ui.basic.DialogTextField
import moe.melody.music.ui.basic.rememberNativeTextFieldHandle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.blur.Backdrop
import moe.melody.music.ui.components.GlassDialogButton
import moe.melody.music.ui.components.GlassDialogButtonRole
import moe.melody.music.ui.coui.GlassPopupAnchor
import moe.melody.music.ui.coui.GlassPopupItem
import moe.melody.music.ui.coui.GlassTransformPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.icon.extended.Edit
import io.github.suqi8.coui.kmp.icon.extended.Link

@Composable
internal fun PlaylistAddMenuPopup(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onImportLink: () -> Unit,
    onImportJson: () -> Unit,
    onCreate: () -> Unit,
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    moe.melody.music.ui.coui.CouiAnchorMenuPopup(anchor = anchor, show = expanded, onDismiss = onDismiss) {
        moe.melody.music.ui.coui.GlassPopupItem(
            text = "链接导入",
            icon = io.github.suqi8.coui.kmp.icon.COUIIcons.Link,
            onClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm)
                onDismiss()
                onImportLink()
            },
        )
        moe.melody.music.ui.coui.GlassPopupItem(
            text = "JSON 导入",
            icon = io.github.suqi8.coui.kmp.icon.COUIIcons.Import,
            onClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm)
                onDismiss()
                onImportJson()
            },
        )
        moe.melody.music.ui.coui.GlassPopupItem(
            text = "手动创建",
            icon = io.github.suqi8.coui.kmp.icon.COUIIcons.Edit,
            onClick = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm)
                onDismiss()
                onCreate()
            },
        )
    }
}



@Composable
internal fun PlaylistLinkImportDialog(
    show: Boolean,
    busy: Boolean,
    status: String?,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    val scheme = COUITheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var link by remember { mutableStateOf("") }
    var imeEnabled by remember { mutableStateOf(true) }
    val fieldHandle = rememberNativeTextFieldHandle()
    LaunchedEffect(show) {
        if (show) {
            link = ""
            imeEnabled = true
        }
    }

    AutoFocusImeEffect(fieldHandle, show && !busy && imeEnabled)

    val hideIme: () -> Unit = {
        imeEnabled = false
        fieldHandle.hideIme()
        keyboard?.hide()
        focusManager.clearFocus()
    }
    val dismiss: () -> Unit = {
        hideIme()
        onDismiss()
    }

    GlassDialog(
        title = "链接导入",
        show = show,
        onDismissRequest = { if (!busy) dismiss() },
        negativeText = "取消",
        negativeEnabled = !busy,
        onNegative = dismiss,
        positiveText = if (busy) "导入中…" else "导入",
        positiveEnabled = link.isNotBlank() && !busy,
        onPositive = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            hideIme()
            onImport(link.trim())
        },
        hasBodyContent = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DialogTextField(
                value = link,
                onValueChange = { link = it },
                hint = "粘贴歌单链接…",
                handle = fieldHandle,
            )
            LoadingDialog(show = busy && !status.isNullOrBlank(), text = status.orEmpty())
        }
    }
}

@Composable
internal fun PlaylistJsonImportDialog(
    show: Boolean,
    busy: Boolean,
    status: String?,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    GlassDialog(
        title = "JSON 导入",
        show = show,
        onDismissRequest = { if (!busy) onDismiss() },
        positiveText = if (busy) "取消" else "关闭",
        onPositive = onDismiss,
        hasBodyContent = false,
    )
}
