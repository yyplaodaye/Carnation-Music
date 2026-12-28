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
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.basic.AutoFocusImeEffect
import moe.melody.music.ui.basic.DialogTextField
import moe.melody.music.ui.basic.rememberNativeTextFieldHandle
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.blur.Backdrop
import moe.melody.music.ui.coui.GlassDialogButton
import moe.melody.music.ui.coui.GlassDialogButtonRole
import moe.melody.music.ui.coui.GlassPopupAnchor
import moe.melody.music.ui.coui.GlassPopupItem
import moe.melody.music.ui.coui.GlassTransformPopup
import moe.melody.music.ui.coui.MiuixTheme
import moe.melody.music.ui.coui.PopupLayout
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Edit
import io.github.suqi8.coui.kmp.icon.extended.Import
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
    val mounted = rememberPopupMounted(expanded)
    if (!mounted.value) return

    val advanced = LocalAdvancedMaterialEnabled.current

    PopupLayout(
        visible = mounted,
        enableWindowDim = false,
        enableBackHandler = false,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        renderInRootScaffold = true,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            PlaylistAddTransformContent(
                expanded = expanded,
                anchor = anchor,
                anchorContent = anchorContent,
                backdrop = backdrop?.takeIf { advanced },
                onDismiss = onDismiss,
                onImportLink = onImportLink,
                onImportJson = onImportJson,
                onCreate = onCreate,
            )
        }
    }
}

@Composable
private fun BoxScope.PlaylistAddTransformContent(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onImportLink: () -> Unit,
    onImportJson: () -> Unit,
    onCreate: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val show = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        show.value = true
    }
    LaunchedEffect(expanded) {
        if (!expanded) show.value = false
    }

    GlassTransformPopup(
        show = show.value,
        onDismissRequest = onDismiss,
        anchor = anchor,
        backdrop = backdrop,
        anchorContent = anchorContent,
    ) {
        GlassPopupItem(
            text = "链接导入",
            icon = COUIIcons.Link,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onDismiss()
                onImportLink()
            },
        )
        GlassPopupItem(
            text = "JSON 导入",
            icon = COUIIcons.Import,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onDismiss()
                onImportJson()
            },
        )
        GlassPopupItem(
            text = "手动创建",
            icon = COUIIcons.Edit,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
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
    val scheme = MiuixTheme.colorScheme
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
        backdrop = backdrop?.takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DialogTextField(
                value = link,
                onValueChange = { link = it },
                hint = "粘贴歌单链接…",
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = scheme.labelPrimary,
                ),
                handle = fieldHandle,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)

                        dismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("取消", style = MiuixTheme.textStyles.buttonL)
                }
                TextButton(
                    text = if (busy) "导入中…" else "导入",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        hideIme()
                        onImport(link.trim())
                    },
                    modifier = Modifier.weight(1f),
                    enabled = link.isNotBlank() && !busy,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }

        LoadingDialog(show = busy && !status.isNullOrBlank(), text = status.orEmpty())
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
        backdrop = backdrop?.takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text(if (busy) "取消" else "关闭", style = MiuixTheme.textStyles.buttonL)
                }
            }
        }

        LoadingDialog(show = busy && !status.isNullOrBlank(), text = status.orEmpty())
    }
}
