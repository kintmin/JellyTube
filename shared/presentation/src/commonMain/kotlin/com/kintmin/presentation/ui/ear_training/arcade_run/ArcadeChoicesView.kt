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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import com.kintmin.presentation.ui.ear_training.common.SoundingBadge
import com.kintmin.presentation.ui.ear_training.common.waterCardFill

/** 더 넓히면 한 손으로 양쪽을 누를 수 없다. */
private val CHOICES_MAX_WIDTH = 560.dp
private val CARD_MIN_HEIGHT = 120.dp
private val KEYBOARD_HEIGHT = 200.dp

private val DOT_RADIUS = 5.dp
private val DOT_LINE_WIDTH = 2.dp
private val JUMP_WIDTH = 64.dp
private val JUMP_BASE_HEIGHT = 8.dp
private val JUMP_HEIGHT_PER_SEMITONE = 4.dp

/** 답하는 자리. 음은 건반에서, 리듬은 칸에서, 나머지는 카드 둘 가운데서 고른다. */
@Composable
internal fun ArcadeChoicesView(data: ArcadeRunUiState, sendIntent: (ArcadeRunIntent) -> Unit, modifier: Modifier = Modifier) {
    val choicesModifier = modifier.widthIn(max = CHOICES_MAX_WIDTH).fillMaxWidth()
    val isAsking = data.phase == Phase.ASKING
    val asked = when (val question = data.question) {
        is ArcadeQuestion.Choice -> question
        is ArcadeQuestion.Grid -> {
            ArcadeGridView(modifier = choicesModifier, data = data, question = question, sendIntent = sendIntent)
            return
        }
    }
    val question = asked.question
    val onClickChoice = { index: Int -> sendIntent(ArcadeRunIntent.OnClickChoice(index)) }
    if (question is ChoiceQuestion.Pitches) {
        val soundingKey = data.playedChoice?.let { question.keys[it] } ?: (data.sounding?.step as? EarTestStep.Key)?.key
        PianoAnswerView(
            modifier = choicesModifier.height(KEYBOARD_HEIGHT),
            keyStateOf = { key ->
                val index = question.keys.indexOf(key)
                val mark = if (index < 0) AnswerMark.EXCLUDED else data.markOf(asked, index)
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
    val intervals = (question as? ChoiceQuestion.Intervals)?.choices?.map { it.semitones }
    Row(
        modifier = choicesModifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        question.choiceNames.indices.forEach { index ->
            ChoiceCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                label = data.labelOf(question, index),
                mark = data.markOf(asked, index),
                isSounding = index == data.soundingChoiceIn(question),
                enabled = isAsking,
                onClick = { onClickChoice(index) },
                picture = intervals?.let { { JumpPicture(semitones = it[index], highest = it.max()) } },
            )
        }
    }
}

/** 두 화음을 견주는 문제는 문제 안에서 보기가 차례로 울린다. */
private fun ArcadeRunUiState.soundingChoiceIn(question: ChoiceQuestion): Int? =
    playedChoice ?: when (val step = sounding?.step.takeIf { question is ChoiceQuestion.MelodyChords }) {
        is EarTestStep.Chord -> step.order
        is EarTestStep.NoteOverChord -> step.chordOrder
        else -> null
    }

@Composable
private fun ChoiceCard(
    label: String,
    mark: AnswerMark,
    isSounding: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: (@Composable () -> Unit)? = null,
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
            picture?.invoke()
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

/** 낮은 음에서 [semitones] 만큼 뛰었다가 돌아온다. 두 카드의 바닥이 맞게 [highest] 만큼 자리를 둔다. 옆으로 벌리면 길이로 읽힌다. */
@Composable
private fun JumpPicture(semitones: Int, highest: Int) {
    val color = JellyTubeTheme.colors.overlayContent
    val lineColor = JellyTubeTheme.colors.overlayContentMuted
    Canvas(modifier = Modifier.size(width = JUMP_WIDTH, height = jumpHeightOf(highest) + DOT_RADIUS * 2)) {
        val radius = DOT_RADIUS.toPx()
        val ground = size.height - radius
        val start = Offset(radius, ground)
        val top = Offset(center.x, ground - jumpHeightOf(semitones).toPx())
        val end = Offset(size.width - radius, ground)
        drawLine(color = lineColor, start = start, end = top, strokeWidth = DOT_LINE_WIDTH.toPx())
        drawLine(color = lineColor, start = top, end = end, strokeWidth = DOT_LINE_WIDTH.toPx())
        listOf(start, top, end).forEach { drawCircle(color = color, radius = radius, center = it) }
    }
}

private fun jumpHeightOf(semitones: Int): Dp = JUMP_BASE_HEIGHT + JUMP_HEIGHT_PER_SEMITONE * semitones

@Preview
@Composable
private fun ArcadeChoicesViewPreview() {
    JellyTubeTheme {
        ArcadeChoicesView(data = ArcadeRunUiState.of(ArcadeGame.INTERVAL).copy(phase = Phase.ASKING), sendIntent = {})
    }
}

@Preview
@Composable
private fun ChoiceCardPreview() {
    JellyTubeTheme {
        ChoiceCard(label = "살짝 뛰었다", mark = AnswerMark.WRONG, isSounding = true, enabled = false, onClick = {})
    }
}

@Preview
@Composable
private fun JumpPicturePreview() {
    JellyTubeTheme { JumpPicture(semitones = 3, highest = 12) }
}
