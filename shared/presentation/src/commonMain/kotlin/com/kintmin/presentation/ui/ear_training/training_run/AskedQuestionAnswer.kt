package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestUiState
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestUiState
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnAnswer
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickCell
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickChoice
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickChord
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickKey
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickSlot
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnEditMelody

/** 누른 것을 답에 담는다. 답하는 동안이 아니면 고른 답은 그대로고, 두 마디짜리 멜로디에서 보이는 마디만 바뀐다. */
internal fun AskedQuestion.answeredWith(answer: OnAnswer): AskedQuestion {
    if (this is AskedQuestion.Dictation && answer is OnEditMelody) return copy(state = state.editedBy(answer.intent))
    if (state.phase != Phase.ANSWERING) return this
    return when (this) {
        is AskedQuestion.Choice -> if (answer is OnClickChoice) copy(state = state.copy(chosen = answer.index)) else this
        is AskedQuestion.Pitch -> if (answer is OnClickKey) copy(state = state.toggled(answer.key)) else this
        is AskedQuestion.BassLine -> when (answer) {
            is OnClickKey -> {
                val canPlace = answer.key in state.question.tonality.bassLineKeys
                copy(state = state.copy(chosenKeys = state.chosenKeys.with(state.nextSlot.takeIf { canPlace }, answer.key)))
            }

            is OnClickSlot -> copy(state = state.copy(chosenKeys = state.chosenKeys.with(answer.index, null)))
            else -> this
        }

        is AskedQuestion.Progression -> when (answer) {
            is OnClickChord -> copy(state = state.copy(chosenChords = state.chosenChords.with(state.nextSlot, answer.chord)))
            is OnClickSlot -> copy(state = state.copy(chosenChords = state.chosenChords.with(answer.index, null)))
            else -> this
        }

        is AskedQuestion.Rhythm -> if (answer is OnClickCell) {
            val hits = state.chosenHits
            copy(state = state.copy(chosenHits = if (answer.hit in hits) hits - answer.hit else hits + answer.hit))
        } else {
            this
        }

        is AskedQuestion.Dictation -> this
    }
}

private fun <T> List<T>.with(slot: Int?, value: T): List<T> = mapIndexed { index, old -> if (index == slot) value else old }

/** 이미 고른 건반은 빼고, 한 음만 고르는 문제에서는 새로 누른 건반으로 바꾼다. */
private fun PitchTestUiState.toggled(key: Int): PitchTestUiState = when {
    key !in test.keysIn(question.tonality) -> this
    key in chosenKeys -> copy(chosenKeys = chosenKeys - key)
    !test.isChord -> copy(chosenKeys = setOf(key))
    chosenKeys.size < test.noteCount -> copy(chosenKeys = chosenKeys + key)
    else -> this
}

private fun MelodyDictationTestUiState.editedBy(intent: MelodyDictationTestIntent): MelodyDictationTestUiState = when (intent) {
    is MelodyDictationTestIntent.OnSelectBar -> copy(bar = intent.bar)
    is MelodyDictationTestIntent.OnTapCell -> placed(intent.cell, intent.step.takeIf { chosen[intent.cell] != it })
    is MelodyDictationTestIntent.OnPlaceNote -> placed(intent.cell, intent.step)
    else -> this
}

private fun MelodyDictationTestUiState.placed(cell: Int, step: Int?): MelodyDictationTestUiState = when {
    !canPlaceAt(cell) -> this
    step == null -> copy(chosen = chosen - cell)
    else -> copy(chosen = chosen + (cell to step))
}

/** 답한 기록에 남길 이름. 여럿을 고르거나 칸을 채우는 문제는 [choices] 가 비고, 두 글자가 같으면 맞힌 것이다. */
internal data class AnswerNames(val choices: List<String>, val answer: String, val chosen: String)

internal val AskedQuestion.answerNames: AnswerNames
    get() = when (this) {
        is AskedQuestion.Choice -> {
            val names = state.question.choiceNames
            AnswerNames(names, answer = names[state.question.answerIndex], chosen = state.chosen?.let(names::get).orEmpty())
        }

        is AskedQuestion.Pitch -> AnswerNames(
            choices = if (state.test.isChord) emptyList() else state.test.keysIn(state.question.tonality).sorted().map { "$it" },
            answer = state.question.answer.sorted().joinToString(" "),
            chosen = state.chosenKeys.sorted().joinToString(" "),
        )

        is AskedQuestion.BassLine ->
            AnswerNames(emptyList(), state.question.answer.joinToString(" "), state.chosenKeys.joinToString(" "))

        is AskedQuestion.Progression ->
            AnswerNames(emptyList(), state.question.answer.joinToString(" "), state.chosenChords.joinToString(" "))

        is AskedQuestion.Rhythm -> {
            val (answer, chosen) = listOf(state.question.answer, state.chosenHits).map { hits ->
                hits.map { "${it.line}:${it.cell.toString().padStart(2, '0')}" }.sorted().joinToString(" ")
            }
            AnswerNames(emptyList(), answer, chosen)
        }

        is AskedQuestion.Dictation -> {
            val (answer, chosen) = listOf(state.question.answer, state.chosen).map { notes ->
                notes.entries.sortedBy { it.key }.joinToString(" ") { (cell, step) -> "$cell:$step" }
            }
            AnswerNames(emptyList(), answer, chosen)
        }
    }
