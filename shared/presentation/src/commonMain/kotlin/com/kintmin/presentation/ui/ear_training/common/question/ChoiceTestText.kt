package com.kintmin.presentation.ui.ear_training.common.question

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.IntervalQuestion.Playing
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.cadence_test.clueIn
import com.kintmin.presentation.ui.ear_training.cadence_test.endingText
import com.kintmin.presentation.ui.ear_training.cadence_test.term
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn
import com.kintmin.presentation.ui.ear_training.interval_test.placeText
import com.kintmin.presentation.ui.ear_training.melody_chord_test.explanation
import com.kintmin.presentation.ui.ear_training.melody_variation_test.explanation
import com.kintmin.presentation.ui.ear_training.meter_test.countingText
import com.kintmin.presentation.ui.ear_training.meter_test.label
import com.kintmin.presentation.ui.ear_training.training.choiceTexts

/** 문제가 차례로 울리는 것. 한꺼번에 울리거나 차례를 알리면 답이 되는 문제에는 없다. */
internal val ChoiceTestUiState.steps: ListeningSteps?
    get() = when (val question = question) {
        is ChoiceQuestion.Intervals -> question.question.playing.stepLabels?.let { labels ->
            ListeningSteps(labels, current = (questionStep as? EarTestStep.Note)?.order)
        }

        is ChoiceQuestion.Cadences -> {
            val tonicLabels = leadInTonality?.let { listOf(TONIC_CHORDS_LABEL, it.tonicName) }.orEmpty()
            val chordCount = question.question.phrases.getValue(question.question.answer).voicings.size
            ListeningSteps(
                labels = tonicLabels + (1 until chordCount).map { "$it" } + "끝",
                current = when (val step = questionStep) {
                    EarTestStep.TonicChords -> 0
                    EarTestStep.Tonic -> 1
                    is EarTestStep.Chord -> tonicLabels.size + step.order
                    else -> null
                },
            )
        }

        is ChoiceQuestion.MelodyVariations ->
            ListeningSteps(listOf("첫 번째 멜로디", "두 번째 멜로디"), current = (questionStep as? EarTestStep.Melody)?.order)

        is ChoiceQuestion.MelodyChords -> ListeningSteps(
            labels = listOf("화음", "맞힐 음"),
            current = when (questionStep) {
                is EarTestStep.Chord -> 0
                is EarTestStep.NoteOverChord -> 1
                else -> null
            },
        )

        is ChoiceQuestion.ChordKinds, is ChoiceQuestion.Meters, is ChoiceQuestion.Pitches -> null
    }

/** 어느 쪽부터 울릴지 모르는 문제에서는 차례로만 부른다. */
private val Playing.stepLabels: List<String>?
    get() = when (this) {
        Playing.UP_AND_DOWN -> listOf("낮은 음", "높은 음", "낮은 음")
        Playing.UP_THEN_TOGETHER, Playing.DOWN_THEN_TOGETHER -> listOf("첫 음", "둘째 음", "함께")
        Playing.TOGETHER -> null
    }

internal val ChoiceTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "잘 들어 보세요"
        Phase.ANSWERING -> leadInTonality?.let(::tonicTitleIn) ?: prompt
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val ChoiceTestUiState.prompt: String
    get() = when (val question = question) {
        is ChoiceQuestion.Intervals -> "두 음의 높이는 얼마나 다른가요?"
        is ChoiceQuestion.ChordKinds -> "어떤 화음이었나요?"
        is ChoiceQuestion.Cadences -> if (leadInTonality == null) "어떻게 이어졌나요?" else "어떻게 끝났나요?"
        is ChoiceQuestion.MelodyVariations -> "어떻게 바뀌었나요?"
        is ChoiceQuestion.Meters -> "몇 박자인가요?"
        is ChoiceQuestion.MelodyChords -> if (question.question.asksRole) "화음의 어떤 음인가요?" else "어느 화음에 든 음인가요?"
        is ChoiceQuestion.Pitches -> "어떤 음이었나요?"
    }

/** 답을 고르는 동안과 채점한 뒤의 글. [isSpoken] 이면 화면 낭독기가 읽을 글이다. */
internal fun ChoiceTestUiState.statusDescriptionOf(isSpoken: Boolean): String {
    if (phase != Phase.GRADED) return "보기를 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
    sounding?.countedBeat?.meter?.let { return countingLineOf(it) }
    val listening = if (isCorrect) "보기를 눌러 다른 소리와 견줘 보세요." else "고른 답과 정답을 이어서 들려줍니다. 보기를 눌러 더 견줘 보세요."
    return "${explanationOf(isSpoken)}\n$listening"
}

/** 세는 숫자가 화면 가운데에 크게 놓여, 작은 화면에서는 긴 풀이와 겹친다. */
private fun ChoiceTestUiState.countingLineOf(meter: Meter): String {
    val isAnswer = meter == (question as? ChoiceQuestion.Meters)?.question?.answer
    return "${if (isAnswer) "정답" else "고른 답"} ${meter.label}를 셉니다."
}

private fun ChoiceTestUiState.explanationOf(isSpoken: Boolean): String = when (val question = question) {
    is ChoiceQuestion.Intervals -> "${answersOf(isSpoken, hasDetail = true)}\n장조에서는 ${question.question.answer.placeText}"
    is ChoiceQuestion.ChordKinds, is ChoiceQuestion.Pitches -> answersOf(isSpoken)
    is ChoiceQuestion.Meters -> "${answersOf(isSpoken)}\n${question.question.answer.countingText}"
    is ChoiceQuestion.MelodyVariations -> question.question.explanation
    is ChoiceQuestion.MelodyChords -> question.question.explanation
    is ChoiceQuestion.Cadences -> when (leadInTonality) {
        null -> "${answersOf(isSpoken, hasDetail = true)}\n${question.question.answer.clueIn(Tonality.MAJOR)}"
        else -> {
            val chosenCadence = chosen?.let(question.choices::get)
            if (isCorrect || chosenCadence == null) {
                question.explain(question.question.answer, isSpoken)
            } else {
                "정답 ${question.explain(question.question.answer, isSpoken)}\n고른 답 ${question.explain(chosenCadence, isSpoken)}"
            }
        }
    }
}

private fun ChoiceQuestion.Cadences.explain(cadence: Cadence, isSpoken: Boolean): String {
    val ending = question.phrases.getValue(cadence).ending.endingText(question.tonality, isSpoken)
    return "${cadence.term}: $ending\n${cadence.clueIn(question.tonality)}"
}

/** 정답과, 틀렸으면 고른 답. */
private fun ChoiceTestUiState.answersOf(isSpoken: Boolean, hasDetail: Boolean = false): String {
    val names = questions.choiceTexts.map { text ->
        listOfNotNull(if (isSpoken) text.spoken else text.name, text.detail.takeIf { hasDetail }).joinToString()
    }
    val chosenLine = chosen?.takeIf { !isCorrect }?.let { "\n고른 답: ${names[it]}" }.orEmpty()
    return "정답: ${names[question.answerIndex]}$chosenLine"
}
