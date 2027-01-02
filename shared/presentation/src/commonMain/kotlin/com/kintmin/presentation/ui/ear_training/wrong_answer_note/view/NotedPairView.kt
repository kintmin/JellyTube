package com.kintmin.presentation.ui.ear_training.wrong_answer_note.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.ProgressBar
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.NotedPair
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.DAYS_TO_SOLVE_PAIR
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.ui.ear_training.common.RecentResultsView
import com.kintmin.presentation.ui.ear_training.common.SoundCard
import com.kintmin.presentation.ui.ear_training.training.choiceTexts
import com.kintmin.presentation.ui.ear_training.training.pairTitleOf

private val SOUND_MIN_WIDTH = 132.dp

/** 헷갈린 짝 하나. 두 소리를 견줘 듣고, 최근에 얼마나 맞혔는지 보고, 그 자리에서 푼다. */
@Composable
internal fun NotedPairView(noted: NotedPair, playingChoice: Int?, onClickSound: (Int) -> Unit, onClickSolve: () -> Unit) {
    val pair = noted.pair
    val questions = pair.lesson.questions
    val texts = pair.choices.map { questions.choiceTexts[questions.choiceNames.orEmpty().indexOf(it)] }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f).semantics { heading() },
                text = pair.lesson.pairTitleOf(pair.choices),
                style = MaterialTheme.typography.titleMedium,
            )
            if (noted.isSolvedToday) {
                Text(text = "오늘 맞힘", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
            }
        }
        CardGrid(items = texts.withIndex().toList(), minCardWidth = SOUND_MIN_WIDTH) { (index, text), modifier ->
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SoundCard(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    text = text,
                    isSounding = index == playingChoice,
                    onClick = { onClickSound(index) },
                )
                HitRate(answers = noted.recentAnswers.filter { it.answer == pair.choices[index] })
            }
        }
        RecentAnswers(answers = noted.recentAnswers)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SolvedDays(modifier = Modifier.weight(1f), count = pair.solvedDayCount)
            OutlinedButton(modifier = Modifier.heightIn(min = 48.dp), colors = JellyTubeButtonColors.secondary(), onClick = onClickSolve) {
                Text("${TrainingRun.SHORT_RUN_COUNT}문제 풀기")
            }
        }
    }
}

private val ChoiceAnswer.isCorrect: Boolean get() = answer == chosen

/** 한 소리를 듣고 맞힌 비율. 최근에 들은 적이 없으면 아무것도 적지 않는다. */
@Composable
private fun HitRate(answers: List<ChoiceAnswer>) {
    if (answers.isEmpty()) return
    val hitCount = answers.count { it.isCorrect }
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "${answers.size}번 중 ${hitCount}번 맞힘" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressBar(modifier = Modifier.weight(1f), progress = hitCount / answers.size.toFloat())
        Text(text = "$hitCount/${answers.size}", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RecentAnswers(answers: List<ChoiceAnswer>) {
    if (answers.isEmpty()) return
    val results = answers.map { it.isCorrect }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RecentResultsView(modifier = Modifier.clearAndSetSemantics {}, results = results, count = results.size, required = null)
        Text(
            text = "최근 ${results.size}번 중 ${results.count { it }}번 맞혔습니다",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Composable
private fun SolvedDays(count: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(DAYS_TO_SOLVE_PAIR) { DayDot(isSolved = it < count) }
        Text(text = "맞힌 날 $count/$DAYS_TO_SOLVE_PAIR", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DayDot(isSolved: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (isSolved) MaterialTheme.colorScheme.tertiary else Color.Transparent,
        border = if (isSolved) null else BorderStroke(2.dp, JellyTubeTheme.colors.contentFaint),
    ) {
        Spacer(Modifier.size(12.dp))
    }
}

internal val previewNotedPair = NotedPair(
    pair = ConfusedPair(
        lesson = EarLesson.INTERVAL_THIRD,
        choices = listOf(EarInterval.MINOR_THIRD.name, EarInterval.MAJOR_THIRD.name),
        missCounts = mapOf(EarInterval.MAJOR_THIRD.name to 3, EarInterval.MINOR_THIRD.name to 1),
        solvedDayCount = 1,
        lastMissedAtMillis = 0,
    ),
    recentAnswers = List(14) { index ->
        ChoiceAnswer(
            answeredAtMillis = index.toLong(),
            kind = SoundKind.INTERVAL,
            answer = if (index % 3 == 0) EarInterval.MINOR_THIRD.name else EarInterval.MAJOR_THIRD.name,
            chosen = if (index in setOf(0, 2, 5)) EarInterval.PERFECT_FIFTH.name else if (index % 3 == 0) EarInterval.MINOR_THIRD.name else EarInterval.MAJOR_THIRD.name,
            elapsedMillis = 0,
        )
    },
    isSolvedToday = true,
)

@Preview
@Composable
private fun NotedPairViewPreview() {
    JellyTubeTheme { NotedPairView(noted = previewNotedPair, playingChoice = null, onClickSound = {}, onClickSolve = {}) }
}

@Preview
@Composable
private fun HitRatePreview() {
    JellyTubeTheme { HitRate(answers = previewNotedPair.recentAnswers) }
}

@Preview
@Composable
private fun RecentAnswersPreview() {
    JellyTubeTheme { RecentAnswers(answers = previewNotedPair.recentAnswers) }
}

@Preview
@Composable
private fun SolvedDaysPreview() {
    JellyTubeTheme { SolvedDays(count = 1) }
}

@Preview
@Composable
private fun DayDotPreview() {
    JellyTubeTheme { DayDot(isSolved = false) }
}
