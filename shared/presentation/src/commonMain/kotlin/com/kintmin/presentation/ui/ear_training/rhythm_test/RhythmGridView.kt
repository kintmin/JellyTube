package com.kintmin.presentation.ui.ear_training.rhythm_test

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.color.DISABLED_CONTENT_ALPHA
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.soundingOutline

/** 폰에서 한 줄에 더 놓으면 옆 칸을 누르기 쉽다. */
private const val MAX_CELLS_PER_ROW = 8
private val CELL_HEIGHT = 52.dp
private val CELL_GAP = 2.dp

/** 박과 박 사이. 박이 한눈에 묶여 보이게 칸 사이보다 넓다. */
private val BEAT_GAP = 6.dp

/** 한 마디를 칸으로 나눈 격자. 칸을 누르면 채우고 다시 누르면 비운다. */
@Composable
internal fun RhythmGridView(
    question: RhythmQuestion,
    isReady: Boolean,
    isEditable: Boolean,
    markOf: (RhythmHit) -> AnswerMark,
    soundingCells: IntRange?,
    onClickCell: (RhythmHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val beatsPerRow = MAX_CELLS_PER_ROW / question.cellsPerBeat
    Column(
        modifier = modifier.alpha(if (isReady) DISABLED_CONTENT_ALPHA else 1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (0 until RhythmQuestion.BEATS).chunked(beatsPerRow).forEach { beats ->
            question.lines.forEach { line ->
                RhythmRowView(
                    question = question,
                    line = line,
                    beats = beats,
                    isEditable = isEditable,
                    markOf = markOf,
                    soundingCells = soundingCells,
                    onClickCell = onClickCell,
                )
            }
        }
    }
}

@Composable
private fun RhythmRowView(
    question: RhythmQuestion,
    line: RhythmLine,
    beats: List<Int>,
    isEditable: Boolean,
    markOf: (RhythmHit) -> AnswerMark,
    soundingCells: IntRange?,
    onClickCell: (RhythmHit) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (question.lines.size > 1) {
            Text(
                modifier = Modifier.clearAndSetSemantics {},
                text = line.label.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = JellyTubeTheme.colors.contentSubtle,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BEAT_GAP)) {
            beats.forEach { beat ->
                val firstCell = beat * question.cellsPerBeat
                val isBeatSounding = soundingCells == firstCell until firstCell + question.cellsPerBeat
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.soundingOutline(isBeatSounding), horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                        repeat(question.cellsPerBeat) { index ->
                            val hit = RhythmHit(line, firstCell + index)
                            RhythmCellView(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(CELL_HEIGHT)
                                    .soundingOutline(!isBeatSounding && soundingCells?.contains(hit.cell) == true),
                                name = question.spokenNameOf(hit),
                                isBeat = index == 0,
                                mark = markOf(hit),
                                isEditable = isEditable,
                                onClick = { onClickCell(hit) },
                            )
                        }
                    }
                    if (line == question.lines.last()) {
                        Text(
                            modifier = Modifier.clearAndSetSemantics {},
                            text = "${beat + 1}박",
                            style = MaterialTheme.typography.labelMedium,
                            color = JellyTubeTheme.colors.contentSubtle,
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RhythmCellView(
    name: String,
    isBeat: Boolean,
    mark: AnswerMark,
    isEditable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isFilled = mark == AnswerMark.CHOSEN || mark == AnswerMark.HIT
    Surface(
        modifier = modifier.semantics {
            contentDescription = name
            stateDescription = when (mark) {
                AnswerMark.CHOSEN -> "채움"
                AnswerMark.HIT -> "맞힌 칸"
                AnswerMark.MISSED -> "놓친 칸"
                AnswerMark.WRONG -> "잘못 채운 칸"
                AnswerMark.IDLE, AnswerMark.EXCLUDED -> "비어 있음"
            }
        },
        checked = mark == AnswerMark.CHOSEN || mark == AnswerMark.HIT || mark == AnswerMark.WRONG,
        onCheckedChange = { onClick() },
        enabled = isEditable,
        shape = MaterialTheme.shapes.extraSmall,
        color = when {
            isFilled -> colorScheme.tertiary
            isBeat -> colorScheme.surfaceContainerHighest
            else -> colorScheme.surface
        },
        border = when (mark) {
            AnswerMark.CHOSEN, AnswerMark.HIT -> null
            AnswerMark.MISSED -> BorderStroke(2.dp, colorScheme.tertiary)
            AnswerMark.WRONG -> BorderStroke(2.dp, JellyTubeTheme.colors.destructiveContent)
            AnswerMark.IDLE, AnswerMark.EXCLUDED -> BorderStroke(1.dp, colorScheme.outline)
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (mark) {
                AnswerMark.HIT -> MarkIcon(isWrong = false, isOnFill = true)
                AnswerMark.MISSED -> MarkIcon(isWrong = false)
                AnswerMark.WRONG -> MarkIcon(isWrong = true)
                AnswerMark.IDLE, AnswerMark.CHOSEN, AnswerMark.EXCLUDED -> Unit
            }
        }
    }
}

@Composable
private fun MarkIcon(isWrong: Boolean, isOnFill: Boolean = false) {
    Icon(
        modifier = Modifier.size(20.dp),
        imageVector = if (isWrong) Icons.Rounded.Close else Icons.Rounded.Check,
        contentDescription = null,
        tint = when {
            isWrong -> JellyTubeTheme.colors.destructiveContent
            isOnFill -> MaterialTheme.colorScheme.onTertiary
            else -> MaterialTheme.colorScheme.tertiary
        },
    )
}

@Preview
@Composable
private fun RhythmGridViewPreview() {
    JellyTubeTheme {
        RhythmGridView(
            question = nextRhythmQuestion(RhythmTest.DRUMS, EarTestLevel.ADVANCED, previous = null),
            isReady = false,
            isEditable = true,
            markOf = { if (it.cell % 4 == 0) AnswerMark.CHOSEN else AnswerMark.IDLE },
            soundingCells = 4..7,
            onClickCell = {},
        )
    }
}
