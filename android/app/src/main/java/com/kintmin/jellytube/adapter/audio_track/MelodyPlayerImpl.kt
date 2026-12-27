package com.kintmin.jellytube.adapter.audio_track

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.os.SystemClock
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.rule.HeldNoteSynth
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.MelodyStream
import kotlin.concurrent.thread

internal class MelodyPlayerImpl : MelodyPlayer {

    private var session: Session? = null
    private var stream: MelodyStream? = null
    private var heldSession: Session? = null
    private var heldNote: HeldNoteSynth? = null

    override val isPlaying: Boolean get() = session?.isFinished == false

    override val currentPositionMs: Long? get() = session?.positionMs

    override fun play(score: MelodyScore, startAtMs: Long, pcmOf: (MelodyMaterial) -> MelodyPcm?) {
        release()
        val stream = MelodyStream(score, startAtMs, pcmOf).also { stream = it }
        session = Session(stream::render, BUFFER_FRAMES, startAtMs)
    }

    override fun setScore(score: MelodyScore) {
        stream?.setScore(score)
    }

    override fun pause() {
        session?.stop()
        session = null
        stream = null
    }

    override fun holdNote(instrument: MelodyInstrument, pitch: Double) {
        release()
        val note = HeldNoteSynth(instrument, pitch, MelodyStream.SAMPLE_RATE).also { heldNote = it }
        heldSession = Session(note::render, HELD_NOTE_BUFFER_FRAMES, startAtMs = 0)
    }

    override fun moveHeldNote(pitch: Double) {
        heldNote?.moveTo(pitch)
    }

    override fun releaseNote() {
        heldNote?.release()
        heldNote = null
    }

    override fun release() {
        pause()
        heldSession?.stop()
        heldSession = null
        heldNote = null
    }

    /** 만들면 바로 소리를 낸다. */
    private class Session(
        private val renderNext: (FloatArray, Int) -> Int,
        bufferFrames: Int,
        private val startAtMs: Long,
    ) {

        @Volatile
        var isFinished = false
            private set

        @Volatile
        private var isStopped = false

        /** 끝까지 넘긴 뒤의 자리. AudioTrack 은 stop() 뒤에 재생 위치를 0 으로 돌려준다. */
        @Volatile
        private var endPositionMs: Long? = null

        private val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(MelodyStream.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minBufferBytes(), bufferFrames * BYTES_PER_FRAME))
            .build()

        private val renderThread = thread(name = "MelodyPlayer") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            render()
        }

        val positionMs: Long
            get() {
                // 위치를 먼저 읽어야 그 사이 stop() 이 불려도 0 으로 튀지 않는다.
                val headPosition = track.playbackHeadPosition
                return endPositionMs ?: (startAtMs + headPosition * 1000L / MelodyStream.SAMPLE_RATE)
            }

        private fun render() {
            val samples = FloatArray(CHUNK_FRAMES * 2)
            var writtenFrames = 0
            track.play()
            while (!isStopped) {
                val frames = renderNext(samples, CHUNK_FRAMES)
                if (frames == 0) break
                track.write(samples, 0, frames * 2, AudioTrack.WRITE_BLOCKING)
                writtenFrames += frames
            }
            if (!isStopped) drain(writtenFrames)
            isFinished = true
        }

        private fun drain(writtenFrames: Int) {
            val remainingMs = (writtenFrames - track.playbackHeadPosition) * 1000L / MelodyStream.SAMPLE_RATE
            endPositionMs = startAtMs + writtenFrames * 1000L / MelodyStream.SAMPLE_RATE
            // stop() 은 넘긴 소리를 마저 낸다. 버퍼를 다 채우지 못한 짧은 소리는 이것이 있어야 나온다.
            track.stop()
            val endAtMs = SystemClock.elapsedRealtime() + remainingMs
            while (!isStopped && SystemClock.elapsedRealtime() < endAtMs) Thread.sleep(DRAIN_POLL_MS)
        }

        fun stop() {
            isStopped = true
            // 막혀 있는 write 를 풀어 스레드가 바로 끝나게 한다.
            track.pause()
            track.flush()
            renderThread.join()
            track.release()
        }

        private fun minBufferBytes() = AudioTrack.getMinBufferSize(
            MelodyStream.SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_FLOAT,
        )
    }

    private companion object {
        const val CHUNK_FRAMES = 960

        /** 100ms. 재생 중에 고친 음표가 이만큼 늦게 들린다. */
        const val BUFFER_FRAMES = 4_800

        /** 40ms. 음표를 끌 때 바뀐 음이 이만큼 늦게 들린다. */
        const val HELD_NOTE_BUFFER_FRAMES = 1_920
        const val BYTES_PER_FRAME = 2 * Float.SIZE_BYTES
        const val DRAIN_POLL_MS = 10L
    }
}
