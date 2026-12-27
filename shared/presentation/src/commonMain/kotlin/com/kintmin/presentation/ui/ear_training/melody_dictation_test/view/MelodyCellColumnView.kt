package com.kintmin.presentation.ui.ear_training.melody_dictation_test.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestUiState
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.solfegeOf
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.spokenCellNameOf
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.spokenSolfegeOf
import kotlin.math.roundToInt

private val STEP_COUNT = STEPS.count()

/** 박자 한 칸의 여덟 음. 누르는 자리와 낭독이 음마다가 아니라 이 칸 하나다. */
@Composable
internal fun MelodyCellColumnView(
    data: MelodyDictationTestUiState,
    cell: Int,
    heldStep: Int?,
    onHold: (step: Int?) -> Unit,
    sendIntent: (MelodyDictationTestIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canPlace = data.canPlaceAt(cell)
    // 제스처는 처음 한 번 붙으므로 최신 값을 읽는 람다로 넘긴다.
    val currentOnHold by rememberUpdatedState(onHold)
    val currentSendIntent by rememberUpdatedState(sendIntent)
    Column(
        modifier = modifier
            .clearAndSetSemantics {
                contentDescription = spokenCellNameOf(cell, data.question.barCount)
                stateDescription = data.spokenStateOf(cell)
                if (canPlace) {
                    // 0 은 빈 칸이고 1 부터 낮은 으뜸음이다.
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = (data.chosen[cell]?.plus(1) ?: 0).toFloat(),
                        range = 0f..STEP_COUNT.toFloat(),
                        steps = STEP_COUNT - 1,
                    )
                    setProgress { value ->
                        val step = value.roundToInt().coerceIn(0, STEP_COUNT) - 1
                        currentSendIntent(MelodyDictationTestIntent.OnPlaceNote(cell, step.takeIf { it >= 0 }))
                        true
                    }
                } else {
                    disabled()
                }
            }
            .pointerInput(cell, canPlace) {
                if (!canPlace) return@pointerInput
                fun stepAt(y: Float) = STEPS.last - (y * STEP_COUNT / size.height).toInt().coerceIn(STEPS)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val pressedStep = stepAt(down.position.y)
                    var step = pressedStep
                    var isMoved = false
                    currentOnHold(step)
                    // 누른 채 화면이 닫히거나 제스처를 빼앗기면 찍지 않는다.
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (change.isConsumed) break
                                currentSendIntent(
                                    if (isMoved) {
                                        MelodyDictationTestIntent.OnPlaceNote(cell, step)
                                    } else {
                                        MelodyDictationTestIntent.OnTapCell(cell, step)
                                    },
                                )
                                break
                            }
                            val movedStep = stepAt(change.position.y)
                            if (movedStep != step) {
                                step = movedStep
                                isMoved = true
                                currentOnHold(step)
                            }
                            change.consume()
                        }
                    } finally {
                        currentOnHold(null)
                    }
                }
            },
    ) {
        STEPS.reversed().forEach { step ->
            NoteCellView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                name = data.question.tonality.solfegeOf(step),
                // 옮기는 동안 원래 음이 남아 있으면 한 칸에 음이 둘로 보인다.
                mark = if (heldStep == null) data.markOf(cell, step) else if (heldStep == step) AnswerMark.CHOSEN else AnswerMark.IDLE,
                isGiven = data.phase == Phase.ANSWERING && data.question.given[cell] == step,
                isBeat = cell % CELLS_PER_BEAT == 0,
                isClosed = data.isClosed(cell),
            )
        }
    }
}

private fun MelodyDictationTestUiState.spokenStateOf(cell: Int): String {
    val chosenName = chosen[cell]?.let(question.tonality::spokenSolfegeOf)
    val answerName = question.answer[cell]?.let(question.tonality::spokenSolfegeOf)
    return when {
        phase == Phase.READY -> "비어 있음"
        isClosed(cell) -> "음이 시작하지 않는 칸"
        cell in question.given -> "$chosenName, 처음부터 놓인 음"
        phase == Phase.ANSWERING -> chosenName ?: "비어 있음"
        chosenName == answerName -> if (answerName == null) "비어 있음" else "$answerName, 맞힌 음"
        chosenName == null -> "놓친 음, 정답은 $answerName"
        answerName == null -> "$chosenName, 잘못 찍은 음"
        else -> "$chosenName, 잘못 찍은 음, 정답은 $answerName"
    }
}

@Preview
@Composable
private fun MelodyCellColumnViewPreview() {
    JellyTubeTheme {
        MelodyCellColumnView(
            modifier = Modifier.size(width = 40.dp, height = 320.dp),
            data = MelodyDictationTestUiState.of(EarTestLevel.INTERMEDIATE).copy(phase = Phase.ANSWERING, chosen = mapOf(0 to 2)),
            cell = 0,
            heldStep = null,
            onHold = {},
            sendIntent = {},
        )
    }
}
