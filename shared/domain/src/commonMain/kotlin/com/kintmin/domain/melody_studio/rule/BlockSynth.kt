package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import kotlin.math.max
import kotlin.math.min

/** 묶음으로 소리를 만드는 목소리 하나. 묶음은 절반의 표본율로 [BlockSynth.BLOCK] 표본이다. */
internal interface BlockVoice {

    val isActive: Boolean

    fun start(pitch: Double, velocity: Double, seed: Int)

    fun stop()

    /** 음이 끝났다. 길이를 따르지 않는 소리는 아무것도 하지 않는다. */
    fun damp()

    /** 묶음의 [from] 부터 끝까지 더한다. [cut] 에서 [damp] 한다. [half] 는 절반의 표본율, [full] 은 원래 표본율이다. */
    fun addTo(half: DoubleArray, full: DoubleArray, from: Int, cut: Int?)
}

/** 베이스 기타와 어쿠스틱 드럼이 함께 쓰는 재생 틀. 좌우가 같은 소리를 낸다. */
internal class BlockSynth(
    notes: List<MelodyNote>,
    bpm: Double,
    sampleRate: Int,
    tailSeconds: Double,
    voiceOf: () -> BlockVoice,
) : NoteSynth {

    /** 자리는 절반의 표본율로 센다. */
    private class TimedNote(val start: Long, val end: Long, val pitch: Double, val velocity: Int, val seed: Int)

    private val tail = (tailSeconds * sampleRate / 2).toLong()

    private val notes = notes
        .map {
            TimedNote(
                start = tickToFrame(it.startTick, bpm, sampleRate) / 2,
                end = tickToFrame(it.endTick, bpm, sampleRate) / 2,
                pitch = it.pitch,
                velocity = it.velocity,
                // 표본의 자리로 만들면 빠르기만 바꿔도 소리가 달라진다
                seed = it.startTick + FIRST_SEED,
            )
        }
        .sortedBy { it.start }

    private val voices = Array(VOICE_COUNT) { voiceOf() }
    private val starts = LongArray(VOICE_COUNT)
    private val releases = LongArray(VOICE_COUNT)
    private val doubler = RateDoubler()

    private val half = DoubleArray(BLOCK)
    private val full = DoubleArray(READY_FRAMES)
    private val ready = FloatArray(READY_FRAMES)
    private var used = READY_FRAMES

    private var clock = 0L
    private var nextNote = 0

    /** 마지막 소리가 되돌리는 필터를 빠져나갔는가. */
    private var isFlushed = true

    override val lengthFrames: Long = this.notes.maxOfOrNull { (it.end + tail) * 2 } ?: 0L

    override val isSilent: Boolean get() = isFlushed && voices.none { it.isActive }

    override fun seekTo(targetFrame: Long) {
        for (voice in voices) voice.stop()
        doubler.reset()
        isFlushed = true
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
            for (i in 0 until count) {
                val sample = ready[used + i] * volume
                out[(done + i) * 2] += sample
                out[(done + i) * 2 + 1] += sample
            }
            done += count
            used += count
        }
    }

    override fun hold(pitch: Double?) {
        for (i in voices.indices) if (releases[i] > clock) {
            voices[i].damp()
            releases[i] = clock
        }
        if (pitch != null) start(pitch, MelodyNote.DEFAULT_VELOCITY, FIRST_SEED, start = clock, release = Long.MAX_VALUE)
    }

    private fun start(pitch: Double, velocity: Int, seed: Int, start: Long, release: Long): Int {
        val i = freeVoice(start)
        voices[i].start(pitch, velocity / MelodyNote.MAX_VELOCITY.toDouble(), seed)
        starts[i] = start
        releases[i] = release
        return i
    }

    private fun renderBlock() {
        used = 0
        val end = clock + BLOCK
        half.fill(0.0)
        full.fill(0.0)
        var isSounding = false
        for (i in voices.indices) {
            // 옮겨 들을 때 건너뛰는 음은 그 자리에 아무것도 남기지 않아야 하므로, 되돌리는 필터를 빠져나갈 한 묶음을 남기고 끊는다
            if (voices[i].isActive && releases[i] < end + BLOCK - tail) voices[i].stop()
            if (!voices[i].isActive) continue
            isSounding = true
            render(i, from = 0, end)
        }
        while (nextNote < notes.size && notes[nextNote].start < end) {
            val note = notes[nextNote++]
            isSounding = true
            render(start(note.pitch, note.velocity, note.seed, note.start, note.end), from = max(0L, note.start - clock).toInt(), end)
        }
        if (isSounding || !isFlushed) doubler.process(half, full, ready) else ready.fill(0f)
        isFlushed = !isSounding
        clock = end
    }

    private fun render(i: Int, from: Int, end: Long) {
        val cut = if (releases[i] in clock until end) max(from.toLong(), releases[i] - clock).toInt() else null
        voices[i].addTo(half, full, from, cut)
    }

    /** 빈 자리가 없으면 [start] 까지 놓은 음부터, 그중에서도 먼저 시작한 음부터 끊는다. */
    private fun freeVoice(start: Long): Int = voices.indices.firstOrNull { !voices[it].isActive }
        ?: voices.indices.minWith(compareBy({ releases[it] > start }, { starts[it] }))

    companion object {
        /** 절반의 표본율로 센다. */
        const val BLOCK = 64
        private const val READY_FRAMES = BLOCK * 2

        /** 화음 만들기가 치는 화음을 베이스의 여운까지 겹쳐도 모자라지 않는 수다. */
        const val VOICE_COUNT = 24

        /** 녹음에 맞춘 값들을 이 씨앗의 소리로 들어 보고 골랐다. */
        private const val FIRST_SEED = 11
    }
}
