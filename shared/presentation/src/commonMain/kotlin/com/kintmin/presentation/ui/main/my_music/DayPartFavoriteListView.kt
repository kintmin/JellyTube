package com.kintmin.presentation.ui.main.my_music

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listen_history.model.DayPart
import com.kintmin.domain.listen_history.rule.ListeningDigest
import com.kintmin.presentation.designsystem.component.list.ActionRow
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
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
internal fun DayPartFavoriteList(
    favorites: List<DayPartFavoriteUiState>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 4.dp),
            text = "최근 ${ListeningDigest.RECENT_DAYS}일 동안 시간대마다 가장 오래 들은 플레이리스트",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
        favorites.forEach { favorite ->
            ActionRow(
                title = "${favorite.dayPart.label} ${favorite.dayPart.hourRangeText}",
                description = favorite.playlistName ?: "들은 기록 없음",
                onClick = null,
                trailing = if (favorite.playlistName == null) null else ({
                    Text(
                        text = favorite.listened.toListenedText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }),
            )
        }
    }
}

@Preview
@Composable
private fun DayPartFavoriteListPreview() {
    JellyTubeTheme {
        DayPartFavoriteList(favorites = MyMusicUiState.getMock().dayPartFavorites)
    }
}
