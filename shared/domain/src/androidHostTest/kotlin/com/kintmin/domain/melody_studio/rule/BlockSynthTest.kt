package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyInstrument.ACOUSTIC_DRUMS
import com.kintmin.domain.melody_studio.model.MelodyInstrument.BASS_GUITAR
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val KICK = 36
private const val SNARE = 38

class BlockSynthTest {

    private val sampleRate = 48_000

    /** 낮은 음과 높은 음. 드럼에서는 킥과 스네어다. */
    private val pitches = mapOf(BASS_GUITAR to (33 to 45), ACOUSTIC_DRUMS to (KICK to SNARE))

    private fun MelodyInstrument.render(notes: List<MelodyNote>, seconds: Double, bpm: Double = 60.0, from: Double = 0.0): List<Float> {
        val frames = (seconds * sampleRate).toInt()
        val out = FloatArray(frames * 2)
        noteSynthOf(this, notes, bpm, sampleRate).apply { seekTo((from * sampleRate).toLong()) }.addTo(out, frames, volume = 1f)
        return out.toList()
    }

    private fun List<Float>.between(from: Double, to: Double) = subList((from * sampleRate).toInt() * 2, (to * sampleRate).toInt() * 2)

    private fun List<Float>.peak(from: Double, to: Double): Float = between(from, to).maxOf { abs(it) }

    private fun List<Float>.size(from: Double, to: Double): Double = sqrt(between(from, to).sumOf { it.toDouble() * it })

    @Test
    fun `나눠 채워도 한 번에 채운 것과 같다`() = pitches.forEach { (instrument, pitches) ->
        val notes = listOf(MelodyNote(0, TICKS_PER_BEAT, pitches.first), MelodyNote(TICKS_PER_BEAT / 2, TICKS_PER_BEAT / 3, pitches.second))
        val whole = instrument.render(notes, seconds = 1.0)

        listOf(1, 77, 1_000).forEach { size ->
            val synth = noteSynthOf(instrument, notes, 60.0, sampleRate)
            val pieces = (0 until sampleRate / size).flatMap { FloatArray(size * 2).also { synth.addTo(it, size, volume = 1f) }.toList() }

            assertEquals("$instrument $size", whole.take(pieces.size), pieces)
        }
    }

    @Test
    fun `음의 중간이나 끝난 뒤로 옮겨도 처음부터 들은 것과 똑같이 이어진다`() = pitches.forEach { (instrument, pitches) ->
        val notes = listOf(
            MelodyNote(1, TICKS_PER_BEAT / 7, pitches.first),
            MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT / 2, pitches.second),
            MelodyNote(TICKS_PER_BEAT * 2, TICKS_PER_BEAT, pitches.first),
        )
        val whole = instrument.render(notes, seconds = 3.0)

        (listOf(0.1, 0.5, 1.0, 1.70001, 2.5) + List(40) { 1.6 + it * 0.0017 }).forEach { from ->
            val moved = instrument.render(notes, seconds = 0.2, from = from)
            assertEquals("$instrument $from", whole.drop((from * sampleRate).toInt() * 2).take(moved.size), moved)
        }
    }

    @Test
    fun `소리를 내던 중에 옮겨도 앞서 내던 소리가 섞이지 않는다`() = pitches.forEach { (instrument, pitches) ->
        val notes = listOf(MelodyNote(0, TICKS_PER_BEAT, pitches.first), MelodyNote(TICKS_PER_BEAT * 5, TICKS_PER_BEAT, pitches.second))
        val synth = noteSynthOf(instrument, notes, 60.0, sampleRate).apply { addTo(FloatArray(sampleRate), sampleRate / 2, volume = 1f) }
        val moved = FloatArray(sampleRate).also { out ->
            synth.seekTo(5L * sampleRate)
            synth.addTo(out, sampleRate / 2, volume = 1f)
        }

        assertEquals("$instrument", instrument.render(notes, seconds = 0.5, from = 5.0), moved.toList())
    }

    @Test
    fun `음은 묶음의 경계가 아니라 적힌 자리에서 시작한다`() = pitches.forEach { (instrument, pitches) ->
        fun onsetOf(bpm: Double): Int {
            val out = instrument.render(listOf(MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT, pitches.second)), seconds = 1.1, bpm = bpm)
            return out.indexOfFirst { it != 0f } / 2
        }
        val delay = onsetOf(60.0) - sampleRate

        listOf(60.02, 60.05, 60.09, 61.0).forEach { bpm ->
            assertEquals("$instrument $bpm", (60.0 * sampleRate / bpm + delay), onsetOf(bpm).toDouble(), 3.0)
        }
    }

    @Test
    fun `길이는 마지막 음의 여운까지 담고 그 뒤에는 들리지 않는다`() = pitches.forEach { (instrument, pitches) ->
        pitches.toList().forEach { midi ->
            val notes = listOf(MelodyNote(0, TICKS_PER_BEAT / 4, midi, velocity = 127))
            val length = noteSynthOf(instrument, notes, 60.0, sampleRate).lengthFrames.toDouble() / sampleRate

            assertTrue("$instrument $midi", instrument.render(notes, length).peak(length - 0.02, length) < 0.001f)
            assertEquals("$instrument $midi", 0f, instrument.render(notes, 0.5, from = length + 0.1).peak(0.0, 0.5))
        }
    }

    @Test
    fun `건반과 세기와 표본율이 어떻든 값이 터지지 않는다`() = pitches.keys.forEach { instrument ->
        for (rate in listOf(44_100, 48_000)) for (midi in 0..127) for (velocity in listOf(1, 64, 127)) {
            val synth = noteSynthOf(instrument, listOf(MelodyNote(0, TICKS_PER_BEAT / 2, midi, velocity)), bpm = 120.0, rate)
            val out = FloatArray(rate / 2).also { synth.addTo(it, rate / 4, volume = 1f) }

            assertTrue("$instrument $rate $midi $velocity", out.all { it.isFinite() && abs(it) < 2f })
        }
    }

    @Test
    fun `드럼은 이어 치면 서로 다르고 같은 자리의 음은 빠르기를 바꿔도 같은 소리다`() = listOf(KICK, SNARE).forEach { midi ->
        fun hitAt(tick: Int, bpm: Double): List<Float> {
            val from = tick * 60 / (bpm * TICKS_PER_BEAT)
            return ACOUSTIC_DRUMS.render(listOf(MelodyNote(tick, TICKS_PER_BEAT, midi)), seconds = 0.3, bpm = bpm, from = from)
        }

        assertEquals("$midi", hitAt(TICKS_PER_BEAT * 4, bpm = 60.0), hitAt(TICKS_PER_BEAT * 4, bpm = 120.0))
        assertNotEquals("$midi", hitAt(0, bpm = 60.0), hitAt(TICKS_PER_BEAT * 4, bpm = 60.0))
    }

    @Test
    fun `베이스는 어느 건반에서나 적힌 높이로 울린다`() {
        fun List<Float>.strengthOf(hertz: Double): Double {
            var real = 0.0
            var imaginary = 0.0
            for (i in 0 until sampleRate) {
                val sample = this[(i + sampleRate / 5) * 2] * (1 - cos(2 * PI * i / sampleRate))
                real += sample * cos(2 * PI * hertz * i / sampleRate)
                imaginary += sample * sin(2 * PI * hertz * i / sampleRate)
            }
            return real * real + imaginary * imaginary
        }
        // 낮은 음의 기음은 1초로는 20센트를 가리지 못해 넷째 배음으로 잰다
        for (midi in listOf(28, 33, 40, 48, 60)) for (cents in listOf(-50, 0, 50)) {
            val out = BASS_GUITAR.render(listOf(MelodyNote(0, TICKS_PER_BEAT * 2, midi, velocity = 127, cents = cents)), seconds = 1.3)
            val (lower, exact, higher) = listOf(-20, 0, 20).map { out.strengthOf(4 * 440 * 2.0.pow((midi - 69 + (cents + it) / 100.0) / 12)) }

            assertTrue("$midi $cents", exact > lower && exact > higher)
        }
    }

    @Test
    fun `베이스는 찍을 수 있는 음이 하나도 사라지지 않는다`() {
        val sizes = MelodyNote.PITCH_RANGE.associateWith { BASS_GUITAR.render(listOf(MelodyNote(0, TICKS_PER_BEAT, it)), 0.5).size(0.0, 0.5) }
        val loudest = sizes.values.max()

        assertEquals(emptyMap<Int, Double>(), sizes.filterValues { it < loudest / 10 })
    }

    @Test
    fun `베이스의 긴 음은 그 위에 짧은 음을 겹쳐 찍어도 끊기지 않는다`() {
        val long = MelodyNote(0, TICKS_PER_BEAT * 3, 33)
        val short = MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT / 4, 45)
        val many = List(30) { MelodyNote(TICKS_PER_BEAT + it, 4, 40 + it) }

        val alone = BASS_GUITAR.render(listOf(long), 2.5).size(2.0, 2.5)
        listOf(listOf(short), many).forEach { others ->
            assertEquals(alone, BASS_GUITAR.render(others + long, 2.5).size(2.0, 2.5), alone * 0.01)
        }
    }

    @Test
    fun `베이스의 긴 음은 그 위의 화음이 빈틈없이 바뀌어 소리 수가 모자라도 끊기지 않는다`() {
        val long = MelodyNote(0, TICKS_PER_BEAT * 3, 33)
        // 음이 묶음의 가운데에서 바뀌는 길이다
        val chords = List(4) { chord -> List(BlockSynth.VOICE_COUNT - 1) { MelodyNote(chord * 101, 101, 45 + it) } }.flatten()

        val alone = BASS_GUITAR.render(listOf(long), 2.5).size(2.0, 2.5)
        assertEquals(alone, BASS_GUITAR.render(chords + long, 2.5).size(2.0, 2.5), alone * 0.01)
    }

    @Test
    fun `드럼은 음의 길이가 달라도 같은 소리다`() = listOf(KICK, SNARE).forEach { midi ->
        val (short, long) = listOf(TICKS_PER_BEAT / 8, TICKS_PER_BEAT * 2).map { ACOUSTIC_DRUMS.render(listOf(MelodyNote(0, it, midi)), 1.4) }

        assertEquals("$midi", long, short)
    }
}
