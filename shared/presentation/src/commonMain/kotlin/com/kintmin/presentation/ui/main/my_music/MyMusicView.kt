package com.kintmin.presentation.ui.main.my_music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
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
import com.kintmin.domain.listening_stats.ListeningDigest
import com.kintmin.domain.listening_stats.model.DayPart
import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import com.kintmin.presentation.extension.toListenedText
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.accentContent
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.common.EmptyStateView
import com.kintmin.presentation.ui.common.SectionHeader
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon

@Composable
fun MyMusicView(
    uiState: MyMusicUiState,
    navigateToAudioMediaList: (ListenedAudioMediaKind) -> Unit,
    navigateToYearInListening: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) {
        Box(modifier = modifier)
        return
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        if (uiState.hasNoRecord) {
            EmptyStateView(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                icon = Icons.Rounded.Equalizer,
                title = "아직 들은 기록이 없습니다",
                description = "한 곡을 30초 넘게 들으면 여기에 쌓입니다",
            )
        } else {
            MonthSummaryCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                listenedText = uiState.monthListened.toListenedText(),
                audioMediaCount = uiState.monthAudioMediaCount,
            )
        }

        SectionHeader(text = "다시 만나보세요")
        ListenedAudioMediaKind.entries.forEach { kind ->
            val count = uiState.countOf(kind)
            SettingItemView(
                title = kind.title,
                description = if (count == 0) kind.emptyText else "${count}곡",
                // 볼 곡이 없으면 들어가도 빈 화면이다.
                onClick = if (count == 0) null else ({ navigateToAudioMediaList(kind) }),
                enabled = count != 0,
                trailing = if (count == 0) null else ({ SettingNavigateIcon(contentDescription = null) }),
            )
        }

        if (!uiState.hasNoRecord) {
            SectionHeader(text = "시간대별 취향", showDivider = true)
            DayPartFavoriteCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                favorites = uiState.dayPartFavorites,
            )

            SectionHeader(text = "돌아보기", showDivider = true)
            SettingItemView(
                title = "연간 결산",
                description = "한 해 동안 들은 시간과 많이 들은 곡",
                onClick = navigateToYearInListening,
                trailing = { SettingNavigateIcon(contentDescription = null) },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

val ListenedAudioMediaKind.title: String
    get() = when (this) {
        ListenedAudioMediaKind.TOP -> "나의 인기곡"
        ListenedAudioMediaKind.STALE -> "한동안 듣지 않은 곡"
        ListenedAudioMediaKind.UNHEARD -> "아직 발견하지 못한 곡"
    }

private val ListenedAudioMediaKind.emptyText: String
    get() = when (this) {
        ListenedAudioMediaKind.TOP -> "최근 ${ListeningDigest.RECENT_DAYS}일 동안 들은 곡이 없습니다"
        ListenedAudioMediaKind.STALE -> "들은 곡을 모두 최근에 들었습니다"
        ListenedAudioMediaKind.UNHEARD -> "모든 곡을 한 번 이상 들었습니다"
    }

private val DayPart.label: String
    get() = when (this) {
        DayPart.DAWN -> "새벽"
        DayPart.MORNING -> "아침"
        DayPart.AFTERNOON -> "오후"
        DayPart.EVENING -> "저녁"
    }

private val DayPart.hourRangeText: String
    get() = "${startHour}시~${startHour + 6}시"

@Composable
private fun MonthSummaryCard(
    listenedText: String,
    audioMediaCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SummaryStat(modifier = Modifier.weight(1f), label = "이번 달 감상 시간", value = listenedText, isAccent = true)
        SummaryStat(modifier = Modifier.weight(1f), label = "이번 달 들은 곡", value = "${audioMediaCount}곡", isAccent = false)
    }
}

@Composable
private fun SummaryStat(label: String, value: String, isAccent: Boolean, modifier: Modifier = Modifier) {
    // 라벨과 값을 한 덩어리로 읽게 한다.
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = if (isAccent) accentContent else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DayPartFavoriteCard(
    favorites: List<DayPartFavoriteUiState>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "최근 ${ListeningDigest.RECENT_DAYS}일 동안 시간대마다 가장 오래 들은 플레이리스트",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = contentMuted,
                    )
                }
                Text(
                    modifier = Modifier.weight(1f),
                    text = favorite.playlistName ?: "들은 기록 없음",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (favorite.playlistName == null) contentMuted else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (favorite.playlistName != null) {
                    Text(
                        modifier = Modifier.padding(start = 12.dp),
                        text = favorite.listened.toListenedText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentMuted,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun MyMusicViewPreview() {
    JellyTubeTheme {
        MyMusicView(
            modifier = Modifier.fillMaxSize(),
            uiState = MyMusicUiState.getMock(),
            navigateToAudioMediaList = {},
            navigateToYearInListening = {},
        )
    }
}

@Preview
@Composable
private fun MyMusicViewEmptyPreview() {
    JellyTubeTheme {
        MyMusicView(
            modifier = Modifier.fillMaxSize(),
            uiState = MyMusicUiState(
                isLoading = false,
                audioMediaCountByKind = mapOf(ListenedAudioMediaKind.UNHEARD to 12),
            ),
            navigateToAudioMediaList = {},
            navigateToYearInListening = {},
        )
    }
}

@Preview
@Composable
private fun MonthSummaryCardPreview() {
    JellyTubeTheme {
        MonthSummaryCard(listenedText = "12시간 34분", audioMediaCount = 87)
    }
}

@Preview
@Composable
private fun DayPartFavoriteCardPreview() {
    JellyTubeTheme {
        DayPartFavoriteCard(favorites = MyMusicUiState.getMock().dayPartFavorites)
    }
}
