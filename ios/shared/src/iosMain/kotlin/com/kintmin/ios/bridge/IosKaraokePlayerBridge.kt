package com.kintmin.ios.bridge

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.port.model.GuideTone
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlin.concurrent.Volatile

/** Swift 가 구현하는 노래방 재생 엔진. 화면마다 하나씩 만든다. */
interface IosKaraokePlayerBridge {
    /** 가이드음은 [guide] 가 오디오 스레드에서 원곡과 같은 시계로 채운다. */
    fun createKaraokeEngine(guide: IosGuideToneSource): IosKaraokeEngine
}

interface IosKaraokeEngine {
    /** 열지 못하면 거짓이다. */
    fun openKaraokeAudio(path: String): Boolean

    fun playKaraoke(fromMs: Long)
    fun pauseKaraoke()

    /** 멈춰 있으면 다음 재생 위치만 바꾼다. */
    fun seekKaraoke(positionMs: Long)

    /** 음원을 열지 않았으면 -1 이다. */
    fun karaokePositionMs(): Long
    fun isKaraokePlaying(): Boolean
    fun setKaraokeOriginalVolume(volume: Float)

    /** 원곡과 따로 한 번 들려준다. 앞서 들려주던 것은 끊는다. */
    fun playKaraokePreview(samples: FloatArray, sampleRate: Int)
    fun releaseKaraokeEngine()
}

/**
 * 가이드음 소리는 공통 [GuideTone] 이 정한다 — Swift 가 따로 만들면 두 플랫폼의 가이드음이 달라진다.
 * [render] 는 오디오 스레드가 부르고 [notes]·[volume] 은 메인 스레드가 바꾼다.
 */
class IosGuideToneSource internal constructor() {

    @Volatile
    internal var notes: List<PitchNote> = emptyList()
        set(value) {
            field = value
            built = null
        }

    @Volatile
    internal var volume: Float = 1f

    @Volatile
    private var built: Built? = null

    private var scratch = FloatArray(0)

    internal val gain: Float get() = volume * GuideTone.GUIDE_MAX_GAIN

    /** 곡의 [startFrame] 번째 프레임부터 [frameCount] 개의 float 를 [out] 에 덮어쓴다. 음수 프레임은 무음이다. */
    @OptIn(ExperimentalForeignApi::class)
    fun render(startFrame: Long, frameCount: Int, sampleRate: Int, out: COpaquePointer?) {
        val target = out?.reinterpret<FloatVar>() ?: return
        val gain = gain
        if (gain == 0f) {
            for (i in 0 until frameCount) target[i] = 0f
            return
        }
        val tone = built?.takeIf { it.sampleRate == sampleRate }
            ?: Built(GuideTone(notes, sampleRate), sampleRate).also { built = it }
        if (scratch.size < frameCount) scratch = FloatArray(frameCount)
        tone.guide.render(startFrame, scratch, frameCount)
        for (i in 0 until frameCount) target[i] = scratch[i] * gain
    }

    private class Built(val guide: GuideTone, val sampleRate: Int)
}
