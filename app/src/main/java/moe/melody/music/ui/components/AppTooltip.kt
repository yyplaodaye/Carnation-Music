package moe.melody.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.suqi8.coui.kmp.basic.Tooltip
import io.github.suqi8.coui.kmp.basic.TooltipBox
import io.github.suqi8.coui.kmp.basic.TooltipState
import io.github.suqi8.coui.kmp.basic.rememberTooltipState
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Info
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import moe.melody.music.ui.coui.GlassIconButton

@Composable
internal fun AppTooltip(
    text: String,
    state: TooltipState,
    content: @Composable () -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = state.isVisible,
        onBackCompleted = { state.dismiss() },
    )
    TooltipBox(
        state = state,
        tooltip = {
            Tooltip(text = text)
        },
        content = content,
    )
}

@Composable
fun AppTooltipIconButton(
    lines: List<String>,
    contentDescription: String = "说明",
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val tooltipState = rememberTooltipState(isPersistent = true)
    AppTooltip(text = lines.joinToString("\n"), state = tooltipState) {
        GlassIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                scope.launch { tooltipState.show() }
            },
        ) {
            TopBarIcon(
                imageVector = COUIIcons.Info,
                contentDescription = contentDescription,
                tint = COUITheme.colorScheme.labelPrimary,
            )
        }
    }
}
