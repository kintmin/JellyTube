package com.kintmin.presentation.ui.year_in_listening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.extension.toListenedText
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.accentContent
import com.kintmin.presentation.theme.contentMuted
import kotlin.time.Duration

@Composable
internal fun MonthlyListenedChart(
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

@Preview
@Composable
private fun MonthlyListenedChartPreview() {
    JellyTubeTheme {
        MonthlyListenedChart(listenedByMonth = YearInListeningUiState.getMock().listenedByMonth)
    }
}
