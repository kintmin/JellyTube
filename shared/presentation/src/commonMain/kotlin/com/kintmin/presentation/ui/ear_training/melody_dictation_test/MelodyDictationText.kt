package com.kintmin.presentation.ui.ear_training.melody_dictation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.tonicName

/** 격자 한 줄의 계이름. */
internal fun Tonality.solfegeOf(step: Int): String {
    val degrees = leadingScale.degrees
    return nameOf(keyOf(degrees[step % degrees.size].semitones))
}

/** 줄의 자리가 보이지 않아도 두 으뜸음을 가릴 수 있는 이름. */
internal fun Tonality.spokenSolfegeOf(step: Int): String = when (step) {
    STEPS.first -> "낮은 ${solfegeOf(step)}"
    STEPS.last -> "높은 ${solfegeOf(step)}"
    else -> solfegeOf(step)
}

internal fun spokenCellNameOf(cell: Int, barCount: Int): String {
    val beat = cell % CELLS_PER_BAR / CELLS_PER_BEAT + 1
    val half = if (cell % CELLS_PER_BEAT == 0) "앞" else "뒤"
    val bar = if (barCount > 1) "${cell / CELLS_PER_BAR + 1}마디 " else ""
    return "$bar${beat}박 $half 칸"
}

internal val MelodyDictationTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "멜로디를 듣고 옮겨 찍으세요"
        Phase.ANSWERING -> when {
            sounding?.isLeadIn != true -> "어떤 멜로디였나요?"
            sounding.countdown != null -> "예비 박입니다"
            else -> "${question.tonality.tonicName}를 기억하세요"
        }

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val MelodyDictationTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> guide
        Phase.ANSWERING -> "$remaining\n누른 채 위아래로 옮기면 음이 바뀝니다. 찍은 음을 다시 누르면 지워집니다."
        Phase.GRADED -> if (isCorrect) "모든 음을 맞혔습니다." else "$gradedCounts\n색칠한 칸은 맞힌 음, 테두리는 정답입니다.\n풀이는 찍은 멜로디를 먼저, 정답을 나중에 들려줍니다."
    }

private val MelodyDictationTestUiState.guide: String
    get() {
        val asked = when (level) {
            EarTestLevel.BEGINNER -> "박자와 첫 음은 알려 줍니다. 나머지 음의 높이를 찍습니다."
            EarTestLevel.INTERMEDIATE -> "음이 시작한 칸과 높이를 함께 찍습니다. 한 박은 두 칸입니다."
            EarTestLevel.ADVANCED -> "멜로디가 두 마디입니다. 음이 시작한 칸과 높이를 함께 찍습니다. 한 박은 두 칸입니다."
        }
        val tonic = question.tonality.tonicName
        val leading = if (question.tonality == Tonality.MINOR) " 솔은 늘 반음 올린 솔♯입니다." else ""
        return "${tonic}와 하이햇 네 번 뒤에 멜로디가 나옵니다.\n$asked\n${tonic}의 높이는 문제마다 바뀝니다.$leading"
    }

private val MelodyDictationTestUiState.remaining: String
    get() = when {
        unplacedCount > 0 -> "음 ${unplacedCount}개를 더 찍으세요."
        emptyBars.isEmpty() -> "다 찍었으면 확인을 누르세요."
        question.barCount == 1 -> "음이 시작한 칸을 눌러 음을 찍으세요."
        else -> "${emptyBars.joinToString { "${it + 1}마디" }}가 비어 있습니다."
    }

private val MelodyDictationTestUiState.gradedCounts: String
    get() {
        if (question.isRhythmGiven) return "음 ${askedCount}개 중 ${pitchHitCount}개를 맞혔습니다."
        val extra = if (extraCount > 0) " 음이 없는 칸에 찍은 것은 ${extraCount}개입니다." else ""
        return "박자 ${askedCount}개 중 ${rhythmHitCount}개, 그중 음높이 ${pitchHitCount}개를 맞혔습니다.$extra"
    }
