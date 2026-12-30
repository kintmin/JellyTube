package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.TimedStep
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

private const val BPM = 110

/** 문제에서 높이가 있는 소리는 모두 이 악기로 낸다. */
internal val EAR_TEST_INSTRUMENT = MelodyInstrument.PIANO

/** 멜로디를 얹을 때 화음의 크기. 멜로디가 시작할 때 화음보다 6dB 크게 들리는 값이다. */
private const val CHORD_VOLUME_UNDER_MELODY = 0.7f

/** 으뜸음을 알려 줄 때 으뜸음이 놓이는 자리. 열두 조가 한 번씩 든다. */
internal val DO_RANGE = 55 until 55 + SEMITONES_PER_OCTAVE

/** 으뜸화음, 버금딸림화음, 딸림화음, 으뜸화음. 베이스 위의 세 음이 가장 가깝게 움직인다. 으뜸음에서 센 반음 수다. */
private val Tonality.cadence: List<List<Int>>
    get() {
        val third = scale.degrees[2].semitones
        val sixth = scale.degrees[5].semitones
        val tonic = listOf(-12, 0, third, 7)
        return listOf(tonic, listOf(-7, 0, 5, sixth), listOf(-5, -1, 2, 7), tonic)
    }

internal fun tonicChordOf(tonicMidi: Int, tonality: Tonality): List<Int> = tonality.cadence.first().map { tonicMidi + it }

/** 차례로 울릴 음을 이어 적는다. */
internal class EarTestLine {

    private val notes = mutableListOf<MelodyNote>()
    private val melodyNotes = mutableListOf<MelodyNote>()

    private val timedSteps = mutableListOf<TimedStep>()

    var tick = 0
        private set

    val steps: List<TimedStep> get() = timedSteps.toList()

    /** 멜로디로 낸 음을 뺀 것. */
    val playedNotes: List<MelodyNote> get() = notes.toList()

    val score: MelodyScore
        get() = MelodyScore(
            bpm = BPM,
            layers = listOf(
                MelodyNoteLayer(
                    EAR_TEST_INSTRUMENT,
                    notes.toList(),
                    volume = if (melodyNotes.isEmpty()) 1f else CHORD_VOLUME_UNDER_MELODY,
                ),
                MelodyNoteLayer(EAR_TEST_INSTRUMENT, melodyNotes.toList()),
            ).filter { it.hasSound },
        )

    /** 여기부터 [step] 이 울린다. [rest] 까지 이어진다. */
    fun mark(step: EarTestStep) {
        timedSteps += TimedStep(tick, step)
    }

    fun play(midis: List<Int>, beats: Int) = write(notes, midis, beats * MelodyNote.TICKS_PER_BEAT)

    fun playNote(midi: Int, lengthTick: Int) = write(notes, listOf(midi), lengthTick)

    /** 화음에 묻히지 않게 따로 낸다. */
    fun playMelody(midi: Int, beats: Int) = write(melodyNotes, listOf(midi), beats * MelodyNote.TICKS_PER_BEAT)

    private fun write(into: MutableList<MelodyNote>, midis: List<Int>, lengthTick: Int) {
        midis.forEach { into += MelodyNote(startTick = tick, lengthTick = lengthTick, midi = it) }
        tick += lengthTick
    }

    /**
     * [chord] 를 치고 한 박 뒤에 얹기를 [melodies] 의 음마다 되풀이한다. 함께 시작하면 멜로디가 화음에 묻히고, 화음을 처음에만 치면
     * 둘째 음이 나올 때는 이미 잦아들어 있다. 다음 음으로 바로 움직이게 앞의 음은 그때까지 누른다.
     * [melodyStep] 은 멜로디가 시작할 때 알릴 것이다.
     */
    fun playOverChord(chord: List<Int>, melodies: List<Int>, melodyStep: EarTestStep? = null) {
        melodies.forEachIndexed { index, melody ->
            val from = tick
            pause()
            melodyStep?.let(::mark)
            val untilNext = if (index < melodies.lastIndex) MelodyNote.TICKS_PER_BEAT else 0
            melodyNotes += MelodyNote(startTick = tick, lengthTick = 3 * MelodyNote.TICKS_PER_BEAT + untilNext, midi = melody)
            tick += 3 * MelodyNote.TICKS_PER_BEAT
            chord.forEach { notes += MelodyNote(startTick = from, lengthTick = tick - from, midi = it) }
        }
    }

    fun rest() {
        timedSteps += TimedStep(tick, step = null)
        tick += MelodyNote.TICKS_PER_BEAT
    }

    fun playChords(chords: List<List<Int>>) = chords.forEachIndexed { index, chord ->
        mark(EarTestStep.Chord(index))
        play(chord, beats = 2)
    }

    fun playBassThenChords(chords: List<List<Int>>) {
        playChords(chords.map { it.take(1) })
        rest()
        playChords(chords)
    }

    /** 화음만 들려주면 어느 음이 으뜸음인지 모를 수 있어 따로 한 번 더 울린다. */
    fun playCadence(tonicMidi: Int, tonality: Tonality) {
        mark(EarTestStep.TonicChords)
        tonality.cadence.forEach { chord -> play(chord.map { tonicMidi + it }, beats = 1) }
        pause()
        mark(EarTestStep.Tonic)
        play(listOf(tonicMidi), beats = 2)
        pause()
    }

    /** 끝맺음을 묻는 문제의 으뜸음. [playCadence] 는 그 자체가 바른마침이라 정답 하나를 먼저 들려주는 셈이 된다. */
    fun playTonic(tonicMidi: Int, tonality: Tonality) {
        mark(EarTestStep.TonicChords)
        play(tonicChordOf(tonicMidi, tonality), beats = 2)
        mark(EarTestStep.Tonic)
        play(listOf(tonicMidi), beats = 2)
        pause()
    }

    /** 울리던 것을 알린 채로 쉰다. 으뜸음은 소리가 그친 뒤에도 기억해야 한다. */
    private fun pause() {
        tick += MelodyNote.TICKS_PER_BEAT
    }
}

/** [leadIn] 이 으뜸음을 알려 주는 소리이고 [write] 가 문제다. */
internal fun earTestSoundOf(leadIn: EarTestLine.() -> Unit = {}, write: EarTestLine.() -> Unit): EarTestSound {
    val line = EarTestLine().apply(leadIn)
    val leadInTick = line.tick
    val score = line.apply(write).score
    return EarTestSound(score, leadInMs = score.msOf(leadInTick), steps = line.steps)
}
