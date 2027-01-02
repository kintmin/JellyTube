package com.kintmin.presentation.ui.ear_training.arcade_run

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.ear_training.arcade.title
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.feeling
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.rhythm_test.missedCellsText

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
        ArcadeGame.INTERVAL -> "소리가 얼마나 높이 뛰었을까요?"
        ArcadeGame.CADENCE -> "어떻게 끝났을까요?"
        ArcadeGame.MELODY_VARIATION -> "두 번째는 어떻게 됐을까요?"
        ArcadeGame.METER -> "어떻게 세면 맞을까요?"
        ArcadeGame.PITCH -> "무슨 음일까요?"
        ArcadeGame.DRUM_RHYTHM -> "드럼이 울린 칸은 어디일까요?"
        ArcadeGame.MELODY_RHYTHM -> "새 음이 나온 칸은 어디일까요?"
        ArcadeGame.MELODY_CHORD -> "어느 쪽이 어울리나요?"
    }

private val ArcadeRunUiState.introduction: String
    get() {
        val question = (question as? ArcadeQuestion.Choice)?.question
        return when {
            run.isMixed && run.stages.size > 1 -> "지나온 소리를 섞어 한 번씩 들려 드립니다."
            run.isMixed -> "다시 듣지 못하니 잘 들어 보세요."
            question == null -> stage.game.gridGuide
            playedChoice != null -> "지금은 '${labelOf(question, playedChoice)}' 쪽입니다."
            question is ChoiceQuestion.Pitches && !stage.keepsTonic ->
                "이번에는 문제마다 '도'의 높이가 바뀝니다. 문제 앞에 나오는 '도'에 맞춰 고르세요."

            question is ChoiceQuestion.Pitches && question.question.tonality == Tonality.MINOR -> "이번에는 '라'에서 시작합니다."
            else -> ""
        }
    }

/** 박을 알리는 소리까지 답으로 여기지 않게, 무엇이 답인지 가려 준다. */
private val ArcadeGame.gridGuide: String
    get() = if (this == ArcadeGame.DRUM_RHYTHM) {
        "드럼이 울린 칸을 모두 채우세요. 일정하게 똑딱이는 소리는 박자일 뿐입니다."
    } else {
        "새 음이 나온 칸을 모두 채우세요. 일정하게 칙칙거리는 소리는 박자일 뿐입니다."
    }

/** 틀린 문제를 풀어 주는 글. */
private val ArcadeQuestion.review: String
    get() = when (this) {
        is ArcadeQuestion.Grid -> asked.state.missedCellsText
        is ArcadeQuestion.Choice -> {
            val answer = question.labelOf(question.answerIndex)
            if (question is ChoiceQuestion.MelodyChords) {
                "$answer 화음에는 멜로디의 음이 들어 있습니다. 다른 쪽은 바로 옆 음과 부딪칩니다."
            } else {
                "정답은 '$answer'입니다."
            }
        }
    }

/** 지금 [question] 의 보기 [index] 를 부르는 말. */
internal fun ArcadeRunUiState.labelOf(question: ChoiceQuestion, index: Int): String =
    if (phase == Phase.INTRO) question.introducedLabelOf(index) else question.labelOf(index)

/** 소개할 때 보기 [index] 를 부르는 말. 두 화음은 이름이 없어 어떻게 들리는지로 부른다. */
internal fun ChoiceQuestion.introducedLabelOf(index: Int): String = when {
    this !is ChoiceQuestion.MelodyChords -> labelOf(index)
    index == answerIndex -> "어울린다"
    else -> "부딪친다"
}

/** 보기 [index] 를 음악 용어 없이 부르는 말. */
internal fun ChoiceQuestion.labelOf(index: Int): String = when (this) {
    is ChoiceQuestion.ChordKinds -> choices[index].text.name
    is ChoiceQuestion.Intervals -> if (choices[index] == choices.maxBy { it.semitones }) "높이 뛰었다" else "살짝 뛰었다"
    is ChoiceQuestion.Cadences -> choices[index].feeling
    is ChoiceQuestion.MelodyVariations -> choices[index].plainName
    is ChoiceQuestion.Meters -> choices[index].countingWords
    is ChoiceQuestion.MelodyChords -> if (index == 0) "첫 번째" else "두 번째"
    is ChoiceQuestion.Pitches -> question.tonality.nameOf(keys[index])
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
