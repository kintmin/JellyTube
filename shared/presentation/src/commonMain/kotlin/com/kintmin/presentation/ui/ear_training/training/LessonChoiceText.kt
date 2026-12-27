package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.melodyChordAnswers
import com.kintmin.domain.ear_training.rule.threeChords
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.extension.withAndParticle
import com.kintmin.presentation.ui.ear_training.cadence_test.term
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.feeling
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.textIn
import com.kintmin.presentation.ui.ear_training.interval_test.label
import com.kintmin.presentation.ui.ear_training.interval_test.sizeText
import com.kintmin.presentation.ui.ear_training.melody_chord_test.text
import com.kintmin.presentation.ui.ear_training.melody_variation_test.text
import com.kintmin.presentation.ui.ear_training.meter_test.groupText
import com.kintmin.presentation.ui.ear_training.meter_test.label
import com.kintmin.presentation.ui.ear_training.meter_test.spokenLabel

/** 하나를 고르는 보기에 적을 글. [choiceNames] 와 같은 차례이고, 여럿을 고르거나 칸을 채우는 과에는 없다. */
internal val LessonQuestions.choiceTexts: List<ChoiceText>
    get() = when (this) {
        is LessonQuestions.Intervals -> choices.map { ChoiceText(name = it.label, detail = it.sizeText) }
        is LessonQuestions.ChordKinds -> choices.map { ChoiceText(name = it.text.term, detail = it.text.name) }
        is LessonQuestions.Cadences -> choices.map { ChoiceText(name = it.feeling, detail = it.term) }
        is LessonQuestions.ThreeChordCadences -> choices.map { it.threeChords.text }
        is LessonQuestions.Meters -> choices.map { ChoiceText(name = it.label, detail = it.groupText, spoken = it.spokenLabel) }
        is LessonQuestions.MelodyVariations -> choices.map { it.text }
        is LessonQuestions.MelodyChords -> level.melodyChordAnswers.map { it.text }
        is LessonQuestions.Pitches ->
            if (test.isChord) emptyList() else keys.sorted().map { ChoiceText(name = tonality.nameOf(it), detail = "") }
        is LessonQuestions.BassLines,
        is LessonQuestions.Progressions,
        is LessonQuestions.Rhythms,
        is LessonQuestions.MelodyDictations,
        -> emptyList()
    }

private val List<ProgressionChord>.text: ChoiceText
    get() {
        val texts = map { it.textIn(Tonality.MAJOR) }
        return ChoiceText(
            name = texts.joinToString(" ") { it.name },
            detail = texts.joinToString(" ") { it.detail },
            spoken = texts.joinToString { it.spoken },
        )
    }

/** 기록의 이름이 [choice] 인 보기를 글 속에서 부르는 이름. 느낌으로 적은 끝맺음만 정해진 이름으로 부른다. */
internal fun LessonQuestions.nameOf(choice: String): String =
    if (this is LessonQuestions.Cadences) Cadence.valueOf(choice).term else choiceTexts[choiceNames.orEmpty().indexOf(choice)].name

/** 헷갈린 두 소리를 함께 부르는 이름. */
internal fun EarLesson.pairTitleOf(choices: List<String>): String =
    choices.map(questions::nameOf).let { (first, second) -> "${first.withAndParticle()} $second" }
