package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.TimedStep
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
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

/** 고른 보기 [chosen] 다음에 정답을 들려준다. 어느 보기가 울리는지도 알리고, 박자는 그 대신 함께 셀 박을 알린다. */
fun ChoiceQuestion.soundOfComparison(chosen: Int): EarTestSound {
    if (this is ChoiceQuestion.Meters) return question.soundOf(EarTestPart.SOLUTION, choices[chosen])
    val (first, second) = listOf(chosen, answerIndex).map { soundOfChoice(it).score }
    val firstEnd = first.noteLayers.maxOf { layer -> layer.notes.maxOf { it.endTick } }
    val secondStart = firstEnd + REST_BEATS * MelodyNote.TICKS_PER_BEAT
    val moved = second.noteLayers.map { layer ->
        layer.copy(notes = layer.notes.map { it.copy(startTick = it.startTick + secondStart) })
    }
    return EarTestSound(
        score = first.copy(layers = first.layers + moved),
        leadInMs = 0,
        steps = listOf(
            TimedStep(startTick = 0, EarTestStep.Choice(chosen)),
            TimedStep(firstEnd, step = null),
            TimedStep(secondStart, EarTestStep.Choice(answerIndex)),
        ),
    )
}

/** 고른 답과 정답 사이를 비우는 박. 멜로디 두 개를 잇는 보기는 그 사이의 쉼과 헷갈리지 않을 만큼 비워야 한다. */
private const val REST_BEATS = 3

private val MelodyScore.noteLayers: List<MelodyNoteLayer> get() = layers.filterIsInstance<MelodyNoteLayer>()

/** 으뜸음부터 다음 으뜸음까지 고를 수 있는 음을 차례로 올라간다. */
fun PitchQuestion.soundOfScale(): EarTestSound {
    val steps = tonality.keys.map(tonality::fromTonic).sorted() + SEMITONES_PER_OCTAVE
    return soundOfKeys(steps.map { tonicMidi + it })
}

/** 정답에서 으뜸음까지 음계를 밟는다. */
fun PitchQuestion.soundToTonic(): EarTestSound = soundOfKeys(walkToTonic())

private fun PitchQuestion.soundOfKeys(midis: List<Int>): EarTestSound = earTestSoundOf { playKeys(midis, doMidi) }

/** 고른 건반 [chosen] 다음에 정답을 들려준다. 한 음이면 정답에서 으뜸음까지 음계를 밟고, 여러 음이면 하나씩 펼친 뒤 함께 울린다. */
fun PitchQuestion.soundOfComparison(chosen: Set<Int>): EarTestSound = earTestSoundOf {
    val chosenMidis = chosen.map(::midiOf).sorted()
    if (test.isChord) play(chosenMidis, beats = 3) else playKeys(chosenMidis, doMidi)
    rest()
    if (test.isChord) {
        playKeys(midis, doMidi)
        rest()
        play(midis, beats = 3)
    } else {
        playKeys(walkToTonic(), doMidi)
    }
}

private fun EarTestLine.playKeys(midis: List<Int>, doMidi: Int) = midis.forEachIndexed { index, midi ->
    mark(EarTestStep.Key((midi - doMidi).mod(SEMITONES_PER_OCTAVE)))
    play(listOf(midi), beats = if (index == midis.lastIndex) 2 else 1)
}
