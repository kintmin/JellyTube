package com.kintmin.presentation.ui.year_in_listening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.extension.toListenedText
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.accentContent
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.common.AudioArtwork
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.common.EmptyStateView
import com.kintmin.presentation.ui.common.SectionHeader
import kotlin.time.Duration
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun YearInListeningScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<YearInListeningViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    YearInListeningScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun YearInListeningScreen(
    uiState: YearInListeningUiState,
    navigateToBack: () -> Unit,
    sendIntent: (YearInListeningIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "연간 결산", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding),
        ) {
            YearSelector(
                year = uiState.year,
                hasNextYear = uiState.hasNextYear,
                onClickPrevious = { sendIntent(YearInListeningIntent.OnClickPreviousYear) },
                onClickNext = { sendIntent(YearInListeningIntent.OnClickNextYear) },
            )

            when {
                uiState.isLoading -> Unit
                uiState.hasNoRecord -> EmptyStateView(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    icon = Icons.Rounded.Equalizer,
                    title = "${uiState.year}년에 들은 기록이 없습니다",
                )
                else -> {
                    YearSummaryCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        uiState = uiState,
                    )

                    SectionHeader(text = "달마다 들은 시간", showDivider = true)
                    MonthlyListenedChart(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        listenedByMonth = uiState.listenedByMonth,
                    )

                    if (uiState.topAudioMedias.isNotEmpty()) {
                        SectionHeader(text = "많이 들은 곡", showDivider = true)
                        uiState.topAudioMedias.forEachIndexed { index, item -> YearTopItemView(rank = index + 1, item = item) }
                    }
                    if (uiState.topPlaylists.isNotEmpty()) {
                        SectionHeader(text = "오래 들은 플레이리스트", showDivider = true)
                        uiState.topPlaylists.forEachIndexed { index, item -> YearTopItemView(rank = index + 1, item = item) }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun YearSelector(
    year: Int,
    hasNextYear: Boolean,
    onClickPrevious: () -> Unit,
    onClickNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(onClick = onClickPrevious) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "이전 해")
        }
        Text(
            modifier = Modifier.width(120.dp).semantics { heading() },
            text = "${year}년",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = onClickNext, enabled = hasNextYear) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "다음 해")
        }
    }
}

@Composable
private fun YearSummaryCard(
    uiState: YearInListeningUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "들은 시간",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = uiState.listened.toListenedText(),
                style = MaterialTheme.typography.headlineSmall,
                color = accentContent,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("재생 횟수" to "${uiState.playCount}회", "들은 곡" to "${uiState.audioMediaCount}곡").forEach { (label, value) ->
                Column(
                    modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyListenedChart(
    listenedByMonth: List<Duration>,
    modifier: Modifier = Modifier,
) {
    val max = listenedByMonth.maxOrNull()?.takeIf { it > Duration.ZERO }
    val peakMonth = listenedByMonth.indexOf(max) + 1
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (max != null) {
            Text(
                modifier = Modifier.padding(horizontal = 4.dp),
                text = "가장 많이 들은 달은 ${peakMonth}월, ${max.toListenedText()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            listenedByMonth.forEachIndexed { index, listened ->
                val fraction = if (max == null) 0f else (listened / max).toFloat()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // 막대 높이만으로는 값을 읽을 수 없다. 달과 시간을 말로 준다.
                        .clearAndSetSemantics { contentDescription = "${index + 1}월 ${listened.toListenedText()}" },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // 조금이라도 들은 달은 빈 달과 구별되게 한다.
                            .fillMaxHeight(if (listened > Duration.ZERO) fraction.coerceAtLeast(0.03f) else 0f)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (index + 1 == peakMonth) accentContent else MaterialTheme.colorScheme.outlineVariant),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(12) { index ->
                Text(
                    modifier = Modifier.weight(1f).clearAndSetSemantics {},
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun YearTopItemView(rank: Int, item: YearTopItemUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            modifier = Modifier.width(20.dp),
            text = "$rank",
            style = MaterialTheme.typography.titleMedium,
            color = contentMuted,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        AudioArtwork(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
            imageFileFullPath = item.imageFileFullPath,
        )
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.valueText,
            style = MaterialTheme.typography.bodyMedium,
            color = contentMuted,
        )
    }
}

@Preview
@Composable
private fun YearInListeningScreenPreview() {
    JellyTubeTheme {
        YearInListeningScreen(uiState = YearInListeningUiState.getMock(), navigateToBack = {}, sendIntent = {})
    }
}

@Preview
@Composable
private fun YearInListeningScreenEmptyPreview() {
    JellyTubeTheme {
        YearInListeningScreen(
            uiState = YearInListeningUiState(year = 2024, hasNextYear = true, isLoading = false),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun YearSelectorPreview() {
    JellyTubeTheme {
        YearSelector(year = 2026, hasNextYear = false, onClickPrevious = {}, onClickNext = {})
    }
}

@Preview
@Composable
private fun YearSummaryCardPreview() {
    JellyTubeTheme {
        YearSummaryCard(uiState = YearInListeningUiState.getMock())
    }
}

@Preview
@Composable
private fun MonthlyListenedChartPreview() {
    JellyTubeTheme {
        MonthlyListenedChart(listenedByMonth = YearInListeningUiState.getMock().listenedByMonth)
    }
}

@Preview
@Composable
private fun YearTopItemViewPreview() {
    JellyTubeTheme {
        YearTopItemView(rank = 1, item = YearInListeningUiState.getMock().topAudioMedias.first())
    }
}
