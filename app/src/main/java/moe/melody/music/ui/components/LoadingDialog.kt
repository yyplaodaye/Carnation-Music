package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowDialog

@Composable
fun LoadingDialog(show: Boolean, text: String) {
    var label by remember { mutableStateOf(text) }
    if (text.isNotBlank() && text != label) label = text

    WindowDialog(
        show = show,
        backgroundColor = COUITheme.colorScheme.backgroundWithCard,
        enableWindowDim = true,
        onDismissRequest = {},
        insideMargin = DpSize(22.dp, 18.dp),
        cornerRadius = 29.dp,
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InfiniteProgressIndicator(
                    modifier = Modifier.size(23.dp),
                    color = COUITheme.colorScheme.primary,
                    size = 23.dp,
                    strokeWidth = 2.3.dp,
                )
                Spacer(Modifier.width(18.dp))
                Text(
                    text = label,
                    color = COUITheme.colorScheme.labelPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
    )
}
