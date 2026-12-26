package com.kintmin.presentation.ui.ear_training.arcade_run

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ArcadeQuestion
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.ear_training.arcade.title
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.feeling
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.tonicName

private val COUNT_WORDS = listOf("하나", "둘", "셋", "넷", "다섯", "여섯", "일곱")

internal val ArcadeRunUiState.statusTitle: String
    get() = when (phase) {
        Phase.INTRO -> if (run.isMixed) "이제부터 한 번씩만" else stage.game.title
        Phase.ASKING -> stage.game.prompt
        Phase.GRADED, Phase.OVER -> if (isCorrect) "맞았습니다" else "아깝습니다"
    }

internal val ArcadeRunUiState.statusDescription: String
    get() = when (phase) {
        Phase.INTRO -> introduction
        Phase.ASKING -> if (run.isMixed) "한 번만 들려 드립니다." else "${run.questionNumber}/${ArcadeRun.QUESTIONS_PER_STAGE}"
        Phase.GRADED, Phase.OVER -> if (isCorrect) "" else question.review
    }

private val ArcadeGame.prompt: String
    get() = when (this) {
        ArcadeGame.CHORD_KIND -> "어떤 기분의 소리일까요?"
        ArcadeGame.INTERVAL -> "어느 쪽만큼 떨어져 있을까요?"
        ArcadeGame.CADENCE -> "어떻게 끝났을까요?"
        ArcadeGame.MELODY_VARIATION -> "두 번째는 어떻게 됐을까요?"
        ArcadeGame.METER -> "어떻게 세면 맞을까요?"
        ArcadeGame.PITCH -> "무슨 음일까요?"
        ArcadeGame.MELODY_CHORD -> "어느 쪽이 어울리나요?"
    }

private val ArcadeRunUiState.introduction: String
    get() {
        val question = question
        return when {
            run.isMixed && run.stages.size > 1 -> "지나온 소리를 섞어 한 번씩 들려 드립니다."
            run.isMixed -> "다시 듣지 못하니 잘 들어 보세요."
            playedChoice != null -> "지금은 '${labelOf(playedChoice)}' 쪽입니다."
            question is ArcadeQuestion.MelodyChords -> "같은 멜로디를 두 화음에 얹어 들려 드립니다."
            question is ArcadeQuestion.Pitches -> when {
                !stage.keepsTonic -> "이번에는 문제마다 '도'의 높이가 바뀝니다. 먼저 들려 드리는 '도'에 맞춰 고르세요."
                question.question.tonality == Tonality.MAJOR -> "먼저 '도'부터 차례로 들어 보세요."
                else -> "이번에는 '라'에서 시작합니다. 먼저 차례로 들어 보세요."
            }

            else -> "먼저 두 소리를 들려 드립니다."
        }
    }

/** 틀린 문제를 풀어 주는 글. */
private val ArcadeQuestion.review: String
    get() = when (this) {
        is ArcadeQuestion.Pitches -> {
            val answer = labelOf(answerIndex)
            val tonic = question.tonality.tonicName
            val solution = if (answer == tonic) "정답을 이어서" else "정답부터 '$tonic'까지"
            "정답은 '$answer'입니다.\n고른 음과 $solution 들려 드립니다."
        }

        is ArcadeQuestion.MelodyChords -> "${labelOf(answerIndex)} 화음에는 멜로디의 음이 들어 있습니다. 다른 쪽은 바로 옆 음과 부딪칩니다."
        else -> "고른 소리와 정답을 이어서 들려 드립니다."
    }

/** 지금 보기 [index] 를 부르는 말. 두 화음은 이름이 없어, 소개할 때는 어떻게 들리는지로 부른다. */
internal fun ArcadeRunUiState.labelOf(index: Int): String = when {
    phase != Phase.INTRO || question !is ArcadeQuestion.MelodyChords -> question.labelOf(index)
    index == question.answerIndex -> "어울린다"
    else -> "부딪친다"
}

/** 보기 [index] 를 음악 용어 없이 부르는 말. */
internal fun ArcadeQuestion.labelOf(index: Int): String = when (this) {
    is ArcadeQuestion.ChordKinds -> choices[index].text.name
    is ArcadeQuestion.Intervals -> if (choices[index] == choices.maxBy { it.semitones }) "넓다" else "좁다"
    is ArcadeQuestion.Cadences -> choices[index].feeling
    is ArcadeQuestion.MelodyVariations -> choices[index].plainName
    is ArcadeQuestion.Meters -> choices[index].countingWords
    is ArcadeQuestion.MelodyChords -> if (index == 0) "첫 번째" else "두 번째"
    is ArcadeQuestion.Pitches -> question.tonality.nameOf(keys[index])
}

private val MelodyVariation.plainName: String
    get() = when (this) {
        MelodyVariation.SAME -> "똑같다"
        MelodyVariation.MOVED -> "통째로 옮겼다"
        MelodyVariation.ENDING -> "끝이 다르다"
        MelodyVariation.RHYTHM -> "리듬이 다르다"
        MelodyVariation.INVERTED -> "위아래로 뒤집었다"
        MelodyVariation.STRETCHED -> "길게 늘였다"
    }

private val Meter.countingWords: String
    get() = if (this == Meter.SIX_EIGHT) "셋씩 두 번" else COUNT_WORDS.take(countsPerBar).joinToString(" ")
