package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTestPart
import com.kintmin.domain.ear_training.model.PitchTestSound
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Scale

private const val BPM = 110

/** 으뜸화음, 버금딸림화음, 딸림화음, 으뜸화음. 베이스 위의 세 음이 가장 가깝게 움직인다. 도에서 센 반음 수다. */
private val CADENCE = listOf(
    listOf(-12, 0, 4, 7),
    listOf(-7, 0, 5, 9),
    listOf(-5, -1, 2, 7),
    listOf(-12, 0, 4, 7),
)

fun PitchQuestion.soundOf(part: PitchTestPart): PitchTestSound = when (part) {
    PitchTestPart.WHOLE -> {
        val line = Line()
        if (test.isRelative) line.playCadence(doMidi)
        val leadInTick = line.tick
        line.play(midis, beats = 3)
        PitchTestSound(line.score, leadInMs = line.score.msOf(leadInTick))
    }

    PitchTestPart.QUESTION -> soundOf { play(midis, beats = 3) }

    PitchTestPart.SOLUTION -> soundOf {
        when {
            test.isChord -> {
                midis.forEach { play(listOf(it), beats = 1) }
                play(midis, beats = 3)
            }

            test.isRelative -> {
                val walk = walkToDo()
                walk.dropLast(1).forEach { play(listOf(it), beats = 1) }
                play(listOf(walk.last()), beats = 2)
            }

            else -> play(midis, beats = 3)
        }
    }
}

/** 채점한 뒤 건반 하나가 내는 소리. */
fun PitchQuestion.soundOfKey(key: Int): MelodyScore = soundOf { play(listOf(midiOf(key)), beats = 2) }.score

/** 정답에서 음계를 밟아 가까운 도까지. 위아래가 갈리는 파와 솔 사이가 음계의 가운데다. */
private fun PitchQuestion.walkToDo(): List<Int> {
    val degree = (0 until Scale.IONIAN.degrees.size).first { majorDegree(it) == midis.first() - doMidi }
    val upperDo = Scale.IONIAN.degrees.size
    val steps = if (degree < upperDo - degree) degree downTo 0 else degree..upperDo
    return steps.map { doMidi + majorDegree(it) }
}

private fun soundOf(write: Line.() -> Unit) = PitchTestSound(Line().apply(write).score, leadInMs = 0)

private class Line {

    private val notes = mutableListOf<MelodyNote>()

    var tick = 0
        private set

    // 떨림이 있는 소리는 음의 높이를 흔든다.
    val score: MelodyScore
        get() = MelodyScore(bpm = BPM, layers = listOf(MelodyNoteLayer(MelodyInstrument.SOFT_LEAD, notes.toList())))

    fun play(midis: List<Int>, beats: Int) {
        val length = beats * MelodyNote.TICKS_PER_BEAT
        midis.forEach { notes += MelodyNote(startTick = tick, lengthTick = length, midi = it) }
        tick += length
    }

    fun rest() {
        tick += MelodyNote.TICKS_PER_BEAT
    }

    /** 화음만 들려주면 어느 음이 도인지 모를 수 있어 도를 따로 한 번 더 울린다. */
    fun playCadence(doMidi: Int) {
        CADENCE.forEach { chord -> play(chord.map { doMidi + it }, beats = 1) }
        rest()
        play(listOf(doMidi), beats = 2)
        rest()
    }
}
