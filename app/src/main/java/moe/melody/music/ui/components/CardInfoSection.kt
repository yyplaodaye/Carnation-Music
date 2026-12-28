package moe.melody.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
@Composable
fun CardInfoSection(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,

    trailing: (@Composable () -> Unit)? = null,
    actions: List<CardInfoAction> = emptyList(),
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = COUITheme.colorScheme.labelTertiary,
            )
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = COUITheme.colorScheme.labelSecondary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,

                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(5.dp))
                Text(
                    text = subtitle,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                    fontSize = 14.sp,
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }

        if (actions.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
                actions.forEach { action ->
                    Spacer(Modifier.height(17.dp))
                    CardInfoActionText(action = action)
                }
                Spacer(Modifier.height(17.dp))
            }
        }
    }
}

data class CardInfoAction(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
private fun CardInfoActionText(action: CardInfoAction) {
    val scheme = COUITheme.colorScheme
    Text(
        text = action.label,
        color = if (action.enabled) scheme.primary else scheme.labelSecondaryVariant.copy(alpha = 0.5f),
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = action.enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = action.onClick,
            ),
    )
}
