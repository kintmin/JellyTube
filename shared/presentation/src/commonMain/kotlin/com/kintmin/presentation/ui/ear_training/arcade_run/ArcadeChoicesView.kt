package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ArcadeQuestion
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import com.kintmin.presentation.ui.ear_training.common.SoundingBadge

/** 더 넓히면 한 손으로 양쪽을 누를 수 없다. */
private val CHOICES_MAX_WIDTH = 560.dp
private val CARD_MIN_HEIGHT = 120.dp
private val KEYBOARD_HEIGHT = 200.dp

private val DOT_RADIUS = 5.dp
private val DOT_LINE_WIDTH = 2.dp
private val DOT_BASE_DISTANCE = 14.dp
private val DOT_DISTANCE_PER_SEMITONE = 6.dp

/** 누르면 바로 답이 되는 보기. 음은 건반에서, 나머지는 카드 둘 가운데서 고른다. */
@Composable
internal fun ArcadeChoicesView(data: ArcadeRunUiState, onClickChoice: (Int) -> Unit, modifier: Modifier = Modifier) {
    val choicesModifier = modifier.widthIn(max = CHOICES_MAX_WIDTH).fillMaxWidth()
    val isAsking = data.phase == Phase.ASKING
    val question = data.question
    if (question is ArcadeQuestion.Pitches) {
        val soundingKey = data.playedChoice?.let { question.keys[it] } ?: (data.sounding?.step as? EarTestStep.Key)?.key
        PianoAnswerView(
            modifier = choicesModifier.height(KEYBOARD_HEIGHT),
            keyStateOf = { key ->
                val index = question.keys.indexOf(key)
                val mark = if (index < 0) AnswerMark.EXCLUDED else data.markOf(index)
                if (mark == AnswerMark.IDLE && key == soundingKey) AnswerMark.CHOSEN else mark
            },
            enabled = isAsking,
            dimsWhenDisabled = false,
            tonality = question.question.tonality,
            soundingKey = soundingKey,
            onClickKey = { onClickChoice(question.keys.indexOf(it)) },
        )
        return
    }
    Row(
        modifier = choicesModifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        question.choiceNames.indices.forEach { index ->
            ChoiceCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                label = data.labelOf(index),
                mark = data.markOf(index),
                isSounding = index == data.soundingChoice,
                enabled = isAsking,
                onClick = { onClickChoice(index) },
                semitones = (question as? ArcadeQuestion.Intervals)?.choices?.get(index)?.semitones,
            )
        }
    }
}

/** 두 화음을 견주는 문제는 문제 안에서 보기가 차례로 울린다. */
private val ArcadeRunUiState.soundingChoice: Int?
    get() = playedChoice ?: when (val step = sounding?.step.takeIf { question is ArcadeQuestion.MelodyChords }) {
        is EarTestStep.Chord -> step.order
        is EarTestStep.NoteOverChord -> step.chordOrder
        else -> null
    }

/** [semitones] 를 주면 두 음 사이를 그만큼 벌려 그린다. */
@Composable
private fun ChoiceCard(
    label: String,
    mark: AnswerMark,
    isSounding: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    semitones: Int? = null,
) {
    val colors = JellyTubeTheme.colors
    val isAnswer = mark == AnswerMark.HIT || mark == AnswerMark.MISSED
    val isWrong = mark == AnswerMark.WRONG
    Surface(
        modifier = modifier,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        // 고를 수 있을 때만 채운다. 소개하는 동안에도 같은 모양이면 누르게 된다.
        color = if (enabled) waterCardFill else Color.Transparent,
        contentColor = colors.overlayContent,
        border = when {
            isSounding -> BorderStroke(3.dp, colors.overlayContent)
            isAnswer -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
            isWrong -> BorderStroke(2.dp, colors.destructiveContent)
            else -> BorderStroke(1.dp, if (enabled) colors.overlayContentMuted else colors.overlayContentFaint)
        },
        onClick = onClick,
    ) {
        if (isSounding) Box(contentAlignment = Alignment.TopEnd) { SoundingBadge(Modifier.padding(8.dp)) }
        Column(
            modifier = Modifier.heightIn(min = CARD_MIN_HEIGHT).padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (semitones != null) DistanceDots(semitones)
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading),
                textAlign = TextAlign.Center,
            )
            if (isAnswer || isWrong) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = if (isWrong) Icons.Rounded.Close else Icons.Rounded.Check,
                        contentDescription = null,
                    )
                    Text(text = if (isWrong) "고른 답" else "정답", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DistanceDots(semitones: Int) {
    val color = JellyTubeTheme.colors.overlayContent
    val lineColor = JellyTubeTheme.colors.overlayContentMuted
    val distance = DOT_BASE_DISTANCE + DOT_DISTANCE_PER_SEMITONE * semitones
    Canvas(modifier = Modifier.size(width = distance + DOT_RADIUS * 2, height = DOT_RADIUS * 2)) {
        val radius = DOT_RADIUS.toPx()
        val left = Offset(radius, center.y)
        val right = Offset(size.width - radius, center.y)
        drawLine(color = lineColor, start = left, end = right, strokeWidth = DOT_LINE_WIDTH.toPx())
        drawCircle(color = color, radius = radius, center = left)
        drawCircle(color = color, radius = radius, center = right)
    }
}

@Preview
@Composable
private fun ArcadeChoicesViewPreview() {
    JellyTubeTheme {
        ArcadeChoicesView(data = ArcadeRunUiState.of(ArcadeGame.INTERVAL).copy(phase = Phase.ASKING), onClickChoice = {})
    }
}

@Preview
@Composable
private fun ChoiceCardPreview() {
    JellyTubeTheme {
        ChoiceCard(label = "좁다", mark = AnswerMark.WRONG, isSounding = true, enabled = false, onClick = {}, semitones = 3)
    }
}

@Preview
@Composable
private fun DistanceDotsPreview() {
    JellyTubeTheme { DistanceDots(semitones = 12) }
}
