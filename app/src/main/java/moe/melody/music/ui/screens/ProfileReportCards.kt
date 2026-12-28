package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.ListeningArtist
import moe.melody.music.music.ListeningPeriod
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileTasteCard(period: ListeningPeriod) {
    ProfileCard {
        ProfileCardHeading("口味", "常听艺人")
        Spacer(Modifier.height(14.dp))
        val total = period.artistDurationMs.coerceAtLeast(1L)
        if (period.topArtists.isEmpty()) ProfileEmptyStats()
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            period.topArtists.forEach { artist ->
                key(artist.name) {
                    ProfileArtistTasteChip(artist, artist.durationMs * 100 / total)
                }
            }
        }
    }
}

@Composable
private fun ProfileArtistTasteChip(artist: ListeningArtist, percentage: Long) {
    val background = COUITheme.colorScheme.secondaryContainer
    val foreground = COUITheme.colorScheme.labelPrimary
    Card(cornerRadius = 20.dp, insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = CardDefaults.defaultColors(color = background, contentColor = foreground)) {
        Text("${artist.name} $percentage%", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = foreground)
    }
}

