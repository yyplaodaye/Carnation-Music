package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import moe.melody.music.ui.coui.GlassCard
import moe.melody.music.ui.coui.MiuixTheme
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Ok
import io.github.suqi8.coui.kmp.icon.extended.Close

@Composable
internal fun CustomizeSheet(
    visible: Boolean,
    title: String,
    confirmEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    HyperSheet(
        visible = visible,
        title = title,
        onDismiss = onDismiss,
        insideMargin = DpSize(0.dp, 0.dp),
        startAction = {
            IconButton(
                onClick = onDismiss,
                backgroundColor = Color.Transparent,
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Icon(
                    imageVector = COUIIcons.Close,
                    contentDescription = "关闭",
                    tint = MiuixTheme.colorScheme.labelPrimary,
                )
            }
        },
        endAction = {
            IconButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                backgroundColor = Color.Transparent,
                modifier = Modifier.padding(end = 12.dp),
            ) {
                Icon(
                    imageVector = COUIIcons.Ok,
                    contentDescription = "确认",
                    tint = if (confirmEnabled) MiuixTheme.colorScheme.labelPrimary
                        else MiuixTheme.colorScheme.disabledNeutral,
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                content(padding)
            }
        }
    }
}
