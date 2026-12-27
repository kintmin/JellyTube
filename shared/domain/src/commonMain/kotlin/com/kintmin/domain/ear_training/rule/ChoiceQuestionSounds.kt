package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 문제의 소리. [fromTonic] 이면 음을 묻는 문제 앞에 으뜸음을 알려 준다. 끝맺음은 첫 화음이 으뜸화음이라 따로 알려 주지 않는다. */
fun ChoiceQuestion.soundOfQuestion(fromTonic: Boolean): EarTestSound = when (this) {
    is ChoiceQuestion.ChordKinds -> question.soundOf(EarTestPart.QUESTION, chosen = null)
    is ChoiceQuestion.Intervals -> question.soundOf(EarTestPart.QUESTION, chosen = null)
    is ChoiceQuestion.Cadences -> question.soundOf(EarTestPart.QUESTION, chosen = null)
    is ChoiceQuestion.MelodyVariations -> question.soundOf(EarTestPart.QUESTION)
    is ChoiceQuestion.Meters -> question.soundOf(EarTestPart.QUESTION, chosen = null)
    is ChoiceQuestion.MelodyChords -> question.soundOf(EarTestPart.QUESTION)
    is ChoiceQuestion.Pitches -> question.soundOf(if (fromTonic) EarTestPart.WHOLE else EarTestPart.QUESTION)
}

/** 보기 하나가 내는 소리. */
fun ChoiceQuestion.soundOfChoice(index: Int): EarTestSound = when (this) {
    is ChoiceQuestion.ChordKinds -> question.soundOfKind(choices[index]).toSound()
    is ChoiceQuestion.Intervals -> question.soundOfInterval(choices[index]).toSound()
    is ChoiceQuestion.Cadences -> question.soundOfCadence(choices[index]).toSound()
    is ChoiceQuestion.MelodyVariations -> question.copy(answer = setOf(choices[index])).soundOf(EarTestPart.QUESTION)
    is ChoiceQuestion.Meters -> question.soundOfMeter(choices[index]).toSound()
    is ChoiceQuestion.MelodyChords -> question.soundOfAnswer(choices[index]).toSound()
    is ChoiceQuestion.Pitches -> question.soundOfKey(keys[index]).toSound()
}

private fun MelodyScore.toSound() = EarTestSound(score = this, leadInMs = 0)

/** 으뜸음부터 다음 으뜸음까지 고를 수 있는 음을 차례로 올라간다. */
fun PitchQuestion.soundOfScale(): EarTestSound {
    val steps = tonality.keys.map(tonality::fromTonic).sorted() + SEMITONES_PER_OCTAVE
    return soundOfKeys(steps.map { tonicMidi + it })
}

/** 정답에서 으뜸음까지 음계를 밟는다. */
fun PitchQuestion.soundToTonic(): EarTestSound = soundOfKeys(walkToTonic())

private fun PitchQuestion.soundOfKeys(midis: List<Int>): EarTestSound = earTestSoundOf {
    midis.forEachIndexed { index, midi ->
        mark(EarTestStep.Key((midi - doMidi).mod(SEMITONES_PER_OCTAVE)))
        play(listOf(midi), beats = if (index == midis.lastIndex) 2 else 1)
    }
}
