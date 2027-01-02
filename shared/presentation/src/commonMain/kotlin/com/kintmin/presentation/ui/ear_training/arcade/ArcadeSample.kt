package com.kintmin.presentation.ui.ear_training.arcade

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.rule.arcadeStagesOf
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.soundOfChoice
import com.kintmin.domain.ear_training.rule.soundOfScale
import com.kintmin.domain.ear_training.rule.soundWithoutCountIn
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeQuestion
import com.kintmin.presentation.ui.ear_training.arcade_run.introducedLabelOf
import com.kintmin.presentation.ui.ear_training.arcade_run.nextArcadeQuestion

/** 게임이 묻는 소리 하나와 그것을 부르는 말. [rhythm] 은 칸을 채우는 게임에서 그 소리가 채우는 칸이다. */
data class ArcadeSample(val text: String, val sound: EarTestSound, val rhythm: RhythmQuestion? = null)

/** [game] 의 판이 처음 소개하는 소리. */
internal fun arcadeSamplesOf(game: ArcadeGame): List<ArcadeSample> =
    when (val asked = nextArcadeQuestion(arcadeStagesOf(game).first(), previous = null)) {
        is ArcadeQuestion.Grid -> {
            val rhythm = asked.asked.state.question
            listOf(
                ArcadeSample(
                    text = if (game == ArcadeGame.DRUM_RHYTHM) "드럼 한 마디" else "멜로디 한 마디",
                    sound = rhythm.soundWithoutCountIn,
                    rhythm = rhythm,
                ),
            )
        }

        is ArcadeQuestion.Choice -> when (val question = asked.question) {
            is ChoiceQuestion.Pitches -> listOf(ArcadeSample(text = "도레미파솔라시도", sound = question.question.soundOfScale()))
            else -> question.choiceNames.indices.map { ArcadeSample(question.introducedLabelOf(it), question.soundOfChoice(it)) }
        }
    }
