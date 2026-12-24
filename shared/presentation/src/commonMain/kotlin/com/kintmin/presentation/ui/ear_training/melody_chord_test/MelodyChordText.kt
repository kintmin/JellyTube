package com.kintmin.presentation.ui.ear_training.melody_chord_test

import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.model.MelodyChordQuestion
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.resolutionInto
import com.kintmin.domain.ear_training.rule.toneClasses
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.textIn

internal val MelodyChordAnswer.text: ChoiceText
    get() = when (this) {
        MelodyChordAnswer.FIRST_CHORD -> ChoiceText(name = "첫 번째", detail = "먼저 울린 화음")
        MelodyChordAnswer.SECOND_CHORD -> ChoiceText(name = "두 번째", detail = "나중에 울린 화음")
        MelodyChordAnswer.ROOT -> ChoiceText(name = "근음", detail = "화음의 뿌리")
        MelodyChordAnswer.THIRD -> ChoiceText(name = "3음", detail = "밝기를 가르는 음")
        MelodyChordAnswer.FIFTH -> ChoiceText(name = "5음", detail = "근음을 받치는 음")
        MelodyChordAnswer.OUTSIDE -> ChoiceText(name = "화음 밖", detail = "화음에 없는 음")
    }

/** 채점한 뒤 보여 줄 까닭. 문제마다 도가 바뀌므로 C장조의 이름으로 적는다. */
internal val MelodyChordQuestion.explanation: String
    get() = if (asksRole) {
        val chord = chords.single()
        val role = if (answer == MelodyChordAnswer.OUTSIDE) relationTo(chord) else "화음의 ${answer.text.name}입니다."
        "C장조라면 ${chord.nameWithTones} 위의 ${melody.toneName}입니다.\n$role"
    } else {
        "C장조라면 멜로디는 ${melody.toneName}입니다.\n" +
            "첫 번째 ${chords.first().nameWithTones}: ${relationTo(chords.first())}\n" +
            "두 번째 ${chords.last().nameWithTones}: ${relationTo(chords.last())}"
    }

private fun MelodyChordQuestion.relationTo(chord: ProgressionChord): String =
    if (melody in chord.toneClasses) "들어 있습니다." else "화음 밖의 음입니다. ${resolutionInto(chord).toneName}로 움직이면 풀립니다."

private val ProgressionChord.nameWithTones: String get() = "${textIn(Tonality.MAJOR).detail}(${toneClasses.joinToString { it.toneName }})"

private val Int.toneName: String get() = PitchName.COMMON[this].label
