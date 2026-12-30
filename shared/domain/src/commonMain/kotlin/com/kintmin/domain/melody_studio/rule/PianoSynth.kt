package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 해머가 줄을 치는 힘부터 계산하는 피아노. 9kHz 위의 소리가 없어 절반의 표본율로 계산하고 마지막에 되돌린다. 구조는 Bank
 * 등(2010), 공명은 Lehtonen 등(2007) 을 따랐고, 상수는 논문과 실제 그랜드 피아노의 녹음에서 왔다.
 */
internal class PianoSynth(notes: List<MelodyNote>, bpm: Double, sampleRate: Int) : NoteSynth {

    /** 자리는 절반의 표본율로 센다. */
    private class TimedNote(val start: Long, val end: Long, val pitch: Double, val velocity: Int)

    private val rate = sampleRate / 2.0
    private val tail = (TAIL_SECONDS * rate).toLong()

    private val notes = notes
        .map { TimedNote(tickToFrame(it.startTick, bpm, sampleRate) / 2, tickToFrame(it.endTick, bpm, sampleRate) / 2, it.pitch, it.velocity) }
        .sortedBy { it.start }

    private val strings = Array(VOICE_COUNT) { StruckString(sampleRate) }
    private val releases = LongArray(VOICE_COUNT)

    private val board = PianoBoard(rate)
    private val dampedStrings = FreeStrings(
        rate,
        List(12) {
            // 친 음과 똑같은 높이의 줄은 지나치게 따라 울려 조금씩 어긋나게 두고, 여운이 한꺼번에 끊기지 않게 길이도 달리한다
            val hertz = 55 * 2.0.pow((it + if (it % 2 == 0) 0.35 else -0.35) / 12)
            val ring = 4.5 * 0.2.pow(it * 5 % 12 / 11.0)
            FreeStrings.Tuning(hertz, low = ring, high = ring * 0.15, highHertz = 3_000.0)
        },
    )
    private val topStrings = FreeStrings(rate, List(6) { FreeStrings.Tuning(97 * 1.13.pow(it), low = 0.4, high = 0.22, highHertz = 6_000.0) })
    private val outlet = PianoOutlet(rate)

    private val left = DoubleArray(BLOCK)
    private val right = DoubleArray(BLOCK)
    private val knock = DoubleArray(BLOCK)
    private val mid = DoubleArray(BLOCK)
    private val side = DoubleArray(BLOCK)
    private val highMid = DoubleArray(BLOCK)
    private val highSide = DoubleArray(BLOCK)
    private val freeLeft = DoubleArray(BLOCK)
    private val freeRight = DoubleArray(BLOCK)

    /** 원래 표본율로 되돌린 한 묶음. 좌우를 번갈아 담는다. */
    private val ready = FloatArray(READY_FRAMES * 2)
    private var used = READY_FRAMES

    private var clock = 0L
    private var nextNote = 0
    private var quietBlocks = 0

    /** 댐퍼가 들린 정도. */
    private var openness = 0.0

    override val lengthFrames: Long = this.notes.maxOfOrNull { (it.end + tail) * 2 } ?: 0L

    override val isSilent: Boolean get() = quietBlocks * BLOCK > tail

    override fun seekTo(targetFrame: Long) {
        for (string in strings) string.stop()
        board.reset()
        dampedStrings.reset()
        topStrings.reset()
        outlet.reset()
        openness = 0.0
        quietBlocks = 0
        val target = targetFrame / 2
        val firstSounding = notes.indexOfFirst { it.end + tail > target }
        nextNote = if (firstSounding < 0) notes.size else firstSounding
        // 묶음의 경계가 처음부터 들을 때와 같아야 소리도 같다
        clock = min(target, notes.getOrNull(nextNote)?.start ?: target) / BLOCK * BLOCK
        do renderBlock() while (clock <= target)
        used = (targetFrame - (clock - BLOCK) * 2).toInt()
    }

    override fun addTo(out: FloatArray, frameCount: Int, volume: Float) {
        var done = 0
        while (done < frameCount) {
            if (used == READY_FRAMES) renderBlock()
            val count = min(frameCount - done, READY_FRAMES - used)
            for (i in 0 until count * 2) out[done * 2 + i] += ready[used * 2 + i] * volume
            done += count
            used += count
        }
    }

    override fun hold(pitch: Double?) {
        for (string in strings) if (string.isHeld) string.damp()
        if (pitch != null) strike(pitch, MelodyNote.DEFAULT_VELOCITY, release = Long.MAX_VALUE)
    }

    /** 친 줄의 번호를 돌려준다. */
    private fun strike(pitch: Double, velocity: Int, release: Long): Int {
        val i = freeString()
        strings[i].strike(pitch, velocity / MelodyNote.MAX_VELOCITY.toDouble())
        releases[i] = release
        return i
    }

    private fun renderBlock() {
        used = 0
        val end = clock + BLOCK
        val isHeld = strings.any { it.isHeld }
        if (isHeld || hasNoteBefore(end) || strings.any { it.isActive }) {
            quietBlocks = 0
        } else if (++quietBlocks * BLOCK > tail) {
            ready.fill(0f)
            clock = end
            return
        }

        left.fill(0.0)
        right.fill(0.0)
        knock.fill(0.0)
        for (i in strings.indices) render(i, from = 0, end)
        while (hasNoteBefore(end)) {
            val note = notes[nextNote++]
            render(strike(note.pitch, note.velocity, note.end), from = max(0L, note.start - clock).toInt(), end)
        }

        board.process(left, right, knock, mid, side, highMid, highSide)
        freeLeft.fill(0.0)
        freeRight.fill(0.0)
        // 건반을 하나라도 누르고 있으면 다른 줄도 따라 울린다
        openness += ((if (isHeld) 1.0 else 0.0) - openness) * 0.12
        dampedStrings.addTo(freeLeft, freeRight, mid, side, openness)
        // 실제 피아노의 맨 위 줄들에는 댐퍼가 없다
        topStrings.addTo(freeLeft, freeRight, highMid, highSide, openness = 1.0)
        outlet.process(left, right, mid, side, freeLeft, freeRight, ready)
        clock = end
    }

    private fun hasNoteBefore(end: Long): Boolean = nextNote < notes.size && notes[nextNote].start < end

    private fun render(i: Int, from: Int, end: Long) {
        val string = strings[i]
        if (string.isHeld && releases[i] < end) {
            val cut = max(from.toLong(), releases[i] - clock).toInt()
            string.render(left, right, knock, from, cut)
            string.damp()
            string.render(left, right, knock, cut, BLOCK)
        } else if (string.isActive) {
            string.render(left, right, knock, from, BLOCK)
        }
    }

    /** 빈 자리가 없으면 놓은 음부터, 그중에서도 먼저 친 음부터 끊는다. */
    private fun freeString(): Int = strings.indices.firstOrNull { !strings[it].isActive && !strings[it].isHeld }
        ?: strings.indices.maxWith(compareBy({ !strings[it].isHeld }, { strings[it].age }))

    companion object {
        const val BLOCK = 64
        private const val READY_FRAMES = BLOCK * 2
        private const val VOICE_COUNT = 24
        private const val TAIL_SECONDS = 1.2
    }
}
