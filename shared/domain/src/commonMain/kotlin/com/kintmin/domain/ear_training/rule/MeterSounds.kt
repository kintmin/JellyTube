package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.CountedBeat
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.MeterQuestion
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

private const val EIGHTH_TICK = MelodyNote.TICKS_PER_BEAT / 2

/** 고른 답과 정답 사이를 비우는 8분음표의 수. 바로 이으면 어디서 바뀌었는지 들리지 않는다. */
private const val GAP_EIGHTHS = 4

/** 보기 하나를 눌렀을 때 들려줄 마디의 수. 센박이 한 번은 돌아와야 박자가 들린다. */
private const val CHOICE_BARS = 2

/** [chosen] 이 틀렸으면 풀이에서 같은 화음을 고른 박자로 먼저 들려준다. 풀이는 드럼을 뺀 문제도 드럼과 함께 들려준다. */
fun MeterQuestion.soundOf(part: EarTestPart, chosen: Meter?): EarTestSound = when (part) {
    EarTestPart.WHOLE, EarTestPart.QUESTION -> EarTestSound(scoreOf(listOf(answer), hasDrums), leadInMs = 0)
    EarTestPart.SOLUTION -> {
        val meters = listOfNotNull(chosen?.takeIf { it != answer }, answer)
        EarTestSound(scoreOf(meters, hasDrums = true), leadInMs = 0, countedBeats = countedBeatsOf(meters))
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. */
fun MeterQuestion.soundOfMeter(meter: Meter): MelodyScore = scoreOf(listOf(meter), hasDrums = true, barCount = CHOICE_BARS)

private fun MeterQuestion.scoreOf(meters: List<Meter>, hasDrums: Boolean, barCount: Int = Int.MAX_VALUE): MelodyScore {
    val bass = mutableListOf<MelodyNote>()
    val chords = mutableListOf<MelodyNote>()
    val melody = mutableListOf<MelodyNote>()
    val drums = mutableListOf<MelodyNote>()
    val hats = mutableListOf<MelodyNote>()
    phraseStarts(meters).forEach { (meter, phraseStart) ->
        phrases.getValue(meter).take(barCount).forEachIndexed { index, bar ->
            val start = phraseStart + index * meter.eighthsPerBar
            bass += noteOf(start, 2, bar.bassMidi, velocity = 127)
            meter.chordVelocitiesWith(hasDrums).forEach { (cell, velocity) -> bar.chord.forEach { chords += noteOf(start + cell, 1, it, velocity) } }
            (bar.melody.keys.sorted() + meter.eighthsPerBar).zipWithNext { cell, next ->
                melody += noteOf(start + cell, next - cell, bar.melody.getValue(cell))
            }
            if (hasDrums) {
                drums += drumNotesOf(bar, start)
                hats += hatNotesOf(meter, start)
            }
        }
    }
    return MelodyScore(
        bpm = bpm,
        layers = listOf(
            MelodyNoteLayer(EAR_TEST_INSTRUMENT, bass, volume = 0.85f),
            MelodyNoteLayer(EAR_TEST_INSTRUMENT, chords, volume = 0.4f),
            MelodyNoteLayer(EAR_TEST_INSTRUMENT, melody, volume = 0.7f),
            MelodyNoteLayer(MelodyInstrument.ACOUSTIC_DRUMS, drums),
            MelodyNoteLayer(MelodyInstrument.DRUMS, hats),
        ).filter { it.hasSound },
    )
}

/** 화음을 짧게 치는 자리와 세기. 드럼이 없는 고급은 첫 박을 덜 세게 쳐, 화음이 바뀌는 것까지 들어야 마디의 시작을 찾는다. */
private fun Meter.chordVelocitiesWith(hasDrums: Boolean): Map<Int, Int> {
    val first = if (hasDrums) 127 else 112
    return when (this) {
        Meter.FOUR -> mapOf(0 to first, 2 to 90, 4 to 100, 6 to 90)
        Meter.THREE -> mapOf(0 to first, 2 to 90, 4 to 90)
        Meter.SIX_EIGHT -> mapOf(0 to first, 2 to 90, 3 to 108, 5 to 90)
        Meter.FIVE -> mapOf(0 to first, 2 to 90, 4 to 90, 6 to 108, 8 to 90)
        Meter.SEVEN -> mapOf(0 to first, 2 to 98, 4 to 108, 6 to 90)
    }
}

private fun drumNotesOf(bar: MeterQuestion.Bar, start: Int): List<MelodyNote> =
    bar.kicks.map { noteOf(start + it, 1, checkNotNull(RhythmLine.KICK.drumMidi), velocity = 127) } +
        bar.snares.map { noteOf(start + it, 1, checkNotNull(RhythmLine.SNARE.drumMidi), velocity = 67) }

/** 어쿠스틱 드럼에는 하이햇이 없다. */
private fun hatNotesOf(meter: Meter, start: Int): List<MelodyNote> =
    List(meter.eighthsPerBar) { noteOf(start + it, 1, CLOSED_HAT, velocity = if (it == 0) 80 else 40) }

private fun noteOf(eighth: Int, length: Int, midi: Int, velocity: Int = MelodyNote.DEFAULT_VELOCITY) =
    MelodyNote(eighth * EIGHTH_TICK, length * EIGHTH_TICK - MELODY_GAP_TICK, midi, velocity)

private fun MeterQuestion.countedBeatsOf(meters: List<Meter>): List<CountedBeat> = phraseStarts(meters).flatMap { (meter, phraseStart) ->
    List(phrases.getValue(meter).size * meter.countsPerBar) { index ->
        CountedBeat(
            startTick = (phraseStart + index * meter.eighthsPerCount) * EIGHTH_TICK,
            meter = meter,
            number = index % meter.countsPerBar + 1,
        )
    }
}

/** 박자마다 그 구절이 시작하는 자리. 처음부터 센 8분음표다. */
private fun MeterQuestion.phraseStarts(meters: List<Meter>): List<Pair<Meter, Int>> {
    val starts = meters.runningFold(0) { start, meter -> start + phrases.getValue(meter).size * meter.eighthsPerBar + GAP_EIGHTHS }
    return meters.zip(starts)
}
