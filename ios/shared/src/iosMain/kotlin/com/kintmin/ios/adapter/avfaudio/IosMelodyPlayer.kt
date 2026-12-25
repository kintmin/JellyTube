package com.kintmin.ios.adapter.avfaudio

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.rule.HeldNoteSynth
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.MelodyStream
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeCompletionDataPlayedBack
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.outputLatency
import platform.AVFAudio.setActive
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create
import kotlin.concurrent.Volatile

/** 모든 호출은 메인 스레드에서 한다. 소리를 만드는 일만 [renderQueue] 가 차례로 한다. */
@OptIn(ExperimentalForeignApi::class)
internal class IosMelodyPlayer : MelodyPlayer {

    private var session: Session? = null
    private var stream: MelodyStream? = null
    private var heldSession: Session? = null
    private var heldNote: HeldNoteSynth? = null
    private val renderQueue = dispatch_queue_create("com.kintmin.jellytube.melody", null)

    /** 끼어들기나 출력 장치 변경으로 엔진이 저절로 멈추면 완료 콜백이 오지 않으므로 엔진 상태도 본다. */
    override val isPlaying: Boolean get() = session?.let { !it.isFinished && it.engine.running } == true

    override val currentPositionMs: Long? get() = session?.positionMs

    override fun play(score: MelodyScore, startAtMs: Long, pcmOf: (MelodyMaterial) -> MelodyPcm?) {
        release()
        activateAudioSession()
        val stream = MelodyStream(score, startAtMs, pcmOf).also { stream = it }
        session = Session(stream::render, CHUNK_FRAMES, BUFFER_COUNT, startAtMs)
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
        // 활성화해야 지금 쓰는 출력의 지연을 읽을 수 있다
        activateAudioSession()
        val note = HeldNoteSynth(instrument, pitch, MelodyStream.SAMPLE_RATE).also { heldNote = it }
        // 완료 콜백은 소리가 나온 뒤에 온다. 블루투스처럼 늦게 나오는 출력이면 그만큼 더 넘겨 두어야 끊기지 않는다.
        val latencyFrames = (AVAudioSession.sharedInstance().outputLatency * MelodyStream.SAMPLE_RATE).toInt()
        heldSession = Session(
            renderNext = note::render,
            chunkFrames = HELD_NOTE_CHUNK_FRAMES,
            bufferCount = BUFFER_COUNT + latencyFrames / HELD_NOTE_CHUNK_FRAMES,
            startAtMs = 0,
        )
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

    /** 메인 재생 엔진은 처음 재생할 때에야 세션을 잡는다. 그 전이면 무음 스위치에 묻힌다. */
    private fun activateAudioSession() {
        AVAudioSession.sharedInstance().apply {
            setCategory(AVAudioSessionCategoryPlayback, error = null)
            setActive(true, error = null)
        }
    }

    /** 만들면 바로 소리를 낸다. */
    private inner class Session(
        private val renderNext: (FloatArray, Int) -> Int,
        private val chunkFrames: Int,
        private val bufferCount: Int,
        private val startAtMs: Long,
    ) {

        val engine = AVAudioEngine()
        private val node = AVAudioPlayerNode()
        private val format = AVAudioFormat(
            standardFormatWithSampleRate = MelodyStream.SAMPLE_RATE.toDouble(),
            channels = 2u,
        )
        private val samples = FloatArray(chunkFrames * 2)

        /** 넘겼지만 아직 다 울리지 않은 버퍼 수. [renderQueue] 에서만 다룬다. */
        private var queuedBuffers = 0
        private var lastPositionMs = startAtMs

        var isFinished = false
            private set

        @Volatile
        private var isStopped = false

        val positionMs: Long
            get() {
                val playerTime = node.lastRenderTime?.let { node.playerTimeForNodeTime(it) } ?: return lastPositionMs
                lastPositionMs = startAtMs + (playerTime.sampleTime * 1000 / MelodyStream.SAMPLE_RATE).coerceAtLeast(0)
                return lastPositionMs
            }

        init {
            engine.attachNode(node)
            engine.connect(node, to = engine.mainMixerNode, format = format)
            engine.prepare()
            if (engine.startAndReturnError(null)) {
                dispatch_async(renderQueue) {
                    repeat(bufferCount) { scheduleNext() }
                    dispatch_async(dispatch_get_main_queue()) {
                        if (!isStopped) node.play()
                        // 낼 소리가 하나도 없으면 완료 콜백이 오지 않는다.
                        finishIfDrained()
                    }
                }
            } else {
                isFinished = true
            }
        }

        private fun scheduleNext() {
            if (isStopped) return
            val frames = renderNext(samples, chunkFrames)
            if (frames == 0) return
            val buffer = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = frames.toUInt())
            buffer.setFrameLength(frames.toUInt())
            val left = buffer.floatChannelData!![0]!!
            val right = buffer.floatChannelData!![1]!!
            for (i in 0 until frames) {
                left[i] = samples[i * 2]
                right[i] = samples[i * 2 + 1]
            }
            queuedBuffers++
            node.scheduleBuffer(
                buffer,
                atTime = null,
                options = 0u,
                completionCallbackType = AVAudioPlayerNodeCompletionDataPlayedBack,
                completionHandler = {
                    dispatch_async(renderQueue) {
                        queuedBuffers--
                        scheduleNext()
                        finishIfDrained()
                    }
                },
            )
        }

        private fun finishIfDrained() = dispatch_async(renderQueue) {
            if (isStopped || queuedBuffers > 0) return@dispatch_async
            dispatch_async(dispatch_get_main_queue()) {
                // 엔진이 돌고 있으면 OS 가 앱을 재생 중으로 보고 백그라운드에서 서스펜드하지 않는다.
                if (!isStopped) {
                    positionMs
                    stop()
                }
            }
        }

        fun stop() {
            isStopped = true
            isFinished = true
            node.stop()
            engine.stop()
        }
    }

    private companion object {
        const val CHUNK_FRAMES = 2_400

        /** 음표를 끌 때 바뀐 음이 [BUFFER_COUNT] 묶음만큼 늦게 들린다. */
        const val HELD_NOTE_CHUNK_FRAMES = 960
        const val BUFFER_COUNT = 4
    }
}
