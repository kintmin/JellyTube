package com.kintmin.ios.bridge

import com.kintmin.presentation.port.playback.GuideToneMixer
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set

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

/** [render] 는 Swift 의 오디오 스레드가 부른다. 소리는 [GuideToneMixer] 가 정한다. */
class IosGuideToneSource internal constructor(private val mixer: GuideToneMixer) {

    private var scratch = FloatArray(0)

    /** 곡의 [startFrame] 번째 프레임부터 [frameCount] 개의 float 를 [out] 에 덮어쓴다. 음수 프레임은 무음이다. */
    @OptIn(ExperimentalForeignApi::class)
    fun render(startFrame: Long, frameCount: Int, sampleRate: Int, out: COpaquePointer?) {
        val target = out?.reinterpret<FloatVar>() ?: return
        if (scratch.size < frameCount) scratch = FloatArray(frameCount)
        mixer.render(startFrame, scratch, frameCount, sampleRate)
        for (i in 0 until frameCount) target[i] = scratch[i]
    }
}
