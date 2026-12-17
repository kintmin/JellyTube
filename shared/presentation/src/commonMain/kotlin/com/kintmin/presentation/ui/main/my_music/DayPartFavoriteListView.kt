package com.kintmin.presentation.ui.main.my_music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listen_history.model.DayPart
import com.kintmin.domain.listen_history.rule.ListeningDigest
import com.kintmin.presentation.designsystem.theme.CardShape
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.extension.toListenedText

internal val DayPart.label: String
    get() = when (this) {
        DayPart.DAWN -> "새벽"
        DayPart.MORNING -> "아침"
        DayPart.AFTERNOON -> "오후"
        DayPart.EVENING -> "저녁"
    }

internal val DayPart.hourRangeText: String
    get() = "${startHour}시~${startHour + 6}시"

@Composable
internal fun DayPartFavoriteCard(
    favorites: List<DayPartFavoriteUiState>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "최근 ${ListeningDigest.RECENT_DAYS}일 동안 시간대마다 가장 오래 들은 플레이리스트",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        favorites.forEach { favorite ->
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(84.dp)) {
                    Text(
                        text = favorite.dayPart.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = favorite.dayPart.hourRangeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }
                Text(
                    modifier = Modifier.weight(1f),
                    text = favorite.playlistName ?: "들은 기록 없음",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (favorite.playlistName == null) JellyTubeTheme.colors.contentMuted else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (favorite.playlistName != null) {
                    Text(
                        modifier = Modifier.padding(start = 12.dp),
                        text = favorite.listened.toListenedText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun DayPartFavoriteCardPreview() {
    JellyTubeTheme {
        DayPartFavoriteCard(favorites = MyMusicUiState.getMock().dayPartFavorites)
    }
}
