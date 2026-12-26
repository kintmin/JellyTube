package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.model.MelodyChordQuestion
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale

/** 멜로디가 놓이는 한 옥타브. 도를 따라 올리면 조에 따라 귀에 거슬리게 높아진다. */
private val MELODY_RANGE = 67 until 67 + SEMITONES_PER_OCTAVE

/** 화음의 근음이 놓이는 한 옥타브. 풀리느라 내려간 멜로디도 화음의 가장 높은 음보다 높다. */
private val ROOT_RANGE = 46 until 46 + SEMITONES_PER_OCTAVE

fun MelodyChordQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { if (asksRole) playCadence(doMidi, Tonality.MAJOR) }) { playQuestion(this@soundOf) }
    EarTestPart.QUESTION -> earTestSoundOf { playQuestion(this@soundOf) }
    EarTestPart.SOLUTION -> earTestSoundOf {
        val melodyMidi = melodyMidiOf(melody)
        chords.forEachIndexed { index, chord ->
            if (index > 0) rest()
            mark(EarTestStep.Chord(index))
            if (melody in chord.toneClasses) {
                chord.toneClasses.map { melodyMidiOf(it) }.sorted().forEach { playMelody(it, beats = 1) }
                rest()
                mark(EarTestStep.Chord(index))
                playOverChord(voicingOf(chord), listOf(melodyMidi))
            } else {
                playOverChord(voicingOf(chord), listOf(melodyMidi, melodyMidi + stepInto(chord, melody)))
            }
        }
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. 맡은 자리를 묻는 문제면 같은 화음 위에서 그 자리의 음을 낸다. */
fun MelodyChordQuestion.soundOfAnswer(answer: MelodyChordAnswer): MelodyScore {
    val chord = if (answer == MelodyChordAnswer.SECOND_CHORD) chords.last() else chords.first()
    val tone = when (answer) {
        this.answer, MelodyChordAnswer.FIRST_CHORD, MelodyChordAnswer.SECOND_CHORD -> melody
        MelodyChordAnswer.ROOT -> chord.toneClasses[0]
        MelodyChordAnswer.THIRD -> chord.toneClasses[1]
        MelodyChordAnswer.FIFTH -> chord.toneClasses[2]
        MelodyChordAnswer.OUTSIDE -> stepAbove(melody)
    }
    return earTestSoundOf { playOverChord(voicingOf(chord), listOf(melodyMidiOf(tone))) }.score
}

private fun EarTestLine.playQuestion(question: MelodyChordQuestion) = question.chords.forEachIndexed { index, chord ->
    if (index > 0) rest()
    mark(EarTestStep.Chord(index))
    playOverChord(question.voicingOf(chord), listOf(question.melodyMidiOf(question.melody)), EarTestStep.NoteOverChord(index))
}

private fun MelodyChordQuestion.voicingOf(chord: ProgressionChord): List<Int> {
    val rootMidi = midiIn(ROOT_RANGE, chord.root)
    return chord.kind.voicing.map { rootMidi + it.semitones }
}

private fun MelodyChordQuestion.melodyMidiOf(tone: Int): Int = midiIn(MELODY_RANGE, tone)

private fun MelodyChordQuestion.midiIn(octave: IntRange, tone: Int): Int =
    octave.first { (it - doMidi - tone).mod(SEMITONES_PER_OCTAVE) == 0 }

/** 화음의 음 [tone] 에서 음계를 한 칸 올라간 음. 3화음은 음계를 한 칸씩 건너뛰어 쌓으므로 늘 화음 밖이다. */
private fun stepAbove(tone: Int): Int = Scale.IONIAN.degrees.map { it.semitones }.let { it[(it.indexOf(tone) + 1) % it.size] }
