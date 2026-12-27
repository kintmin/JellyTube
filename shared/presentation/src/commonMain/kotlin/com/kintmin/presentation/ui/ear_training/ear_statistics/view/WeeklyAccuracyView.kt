package com.kintmin.presentation.ui.ear_training.ear_statistics.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.CardShape
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.topOnly
import com.kintmin.domain.ear_training.model.WeeklyAnswers
import com.kintmin.presentation.ui.ear_training.ear_statistics.hitPercent
import com.kintmin.presentation.ui.ear_training.ear_statistics.weekText

private val BAR_MAX_HEIGHT = 96.dp
private val BAR_GAP = 4.dp

/** 글자를 두 배로 키워도 비율이 막대의 폭 안에 들어간다. */
private const val PERCENT_MIN_FONT_SCALE = .5f

/** 주마다 맞힌 비율. 오래된 주부터 놓고, 답하지 않은 주는 비워 둔다. */
@Composable
internal fun WeeklyAccuracyView(weeks: List<WeeklyAnswers>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BAR_GAP),
            verticalAlignment = Alignment.Bottom,
        ) {
            weeks.forEach { WeekBar(modifier = Modifier.weight(1f), week = it) }
        }
        Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(weeks.first(), weeks.last()).forEach {
                Text(text = it.weekText, style = MaterialTheme.typography.labelSmall, color = JellyTubeTheme.colors.contentMuted)
            }
        }
    }
}

@Composable
private fun WeekBar(week: WeeklyAnswers, modifier: Modifier = Modifier) {
    val percent = week.hitPercent
    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = week.weekText + (percent?.let { " ${week.answerCount}문제 중 ${it}% 맞힘" } ?: " 답한 문제 없음")
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (percent != null) {
            Text(
                modifier = Modifier.padding(bottom = 4.dp),
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.labelSmall.fontSize * PERCENT_MIN_FONT_SCALE,
                    maxFontSize = MaterialTheme.typography.labelSmall.fontSize,
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // 하나도 맞히지 못한 주도 답하지 않은 주와 구별되게 한다.
                .height(BAR_MAX_HEIGHT * (percent?.coerceAtLeast(2) ?: 0) / 100)
                .clip(MaterialTheme.shapes.extraSmall.topOnly())
                .background(if (week.weeksAgo == 0) JellyTubeTheme.colors.accentContent else JellyTubeTheme.colors.contentFaint),
        )
    }
}

@Preview
@Composable
private fun WeeklyAccuracyViewPreview() {
    JellyTubeTheme {
        WeeklyAccuracyView(weeks = (7 downTo 0).map { WeeklyAnswers(weeksAgo = it, answerCount = it % 4 * 10, correctCount = it % 4 * 7) })
    }
}

@Preview
@Composable
private fun WeekBarPreview() {
    JellyTubeTheme { WeekBar(week = WeeklyAnswers(weeksAgo = 0, answerCount = 40, correctCount = 34)) }
}
