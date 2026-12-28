package moe.melody.music.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward
val SectionSpacing = 20.dp
val SectionTitleHorizontalPadding = 26.dp
val SectionCardHorizontalPadding = 16.dp
val SectionHeadingTopPadding = 4.dp
val SectionHeadingBottomPadding = 12.dp

@Composable
internal fun SectionArrowHeading(text: String, onClick: () -> Unit,
                                 startPadding: Dp = 26.dp, endPadding: Dp = 16.dp) {
    Row(Modifier.fillMaxWidth().padding(start = startPadding, end = endPadding),
        verticalAlignment = Alignment.CenterVertically) {
        SectionHeading(text, modifier = Modifier.weight(1f))
        IconButton(onClick = onClick, backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
            minWidth = 40.dp, minHeight = 40.dp) {
            Icon(COUIIcons.ChevronForward, "查看$text",
                modifier = Modifier.size(20.dp), tint = COUITheme.colorScheme.labelPrimary)
        }
    }
}

@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
) {
    Text(
        text = text,
        color = COUITheme.colorScheme.labelPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(
            start = startPadding,
            end = endPadding,
            top = SectionHeadingTopPadding,
            bottom = SectionHeadingBottomPadding,
        ),
    )
}
