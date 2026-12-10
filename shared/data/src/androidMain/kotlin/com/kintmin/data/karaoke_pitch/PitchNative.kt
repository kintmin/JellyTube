package com.kintmin.data.karaoke_pitch

import androidx.annotation.Keep

/**
 * `shared/data/native/pitch` 의 JNI 입구. JNI 심볼이 이 클래스의 패키지·이름으로 묶여 R8 이 이름을
 * 바꾸지 못하게 둔다. 실패는 RuntimeException 으로 오고, [ChunkListener] 가 던진 예외는 그대로 온다.
 */
@Keep
internal object PitchNative {

    init {
        System.loadLibrary("jellytube_pitch")
    }

    /** [interleaved] 앞 [frames] 프레임의 채널을 섞어 [out] 의 [outOffset] 부터 쓴다. */
    @JvmStatic external fun downmix(interleaved: FloatArray, frames: Int, channels: Int, out: FloatArray, outOffset: Int)

    /** 모노 PCM 을 16kHz 로 바꾼다. */
    @JvmStatic external fun resample(pcm: FloatArray, rateIn: Int): FloatArray

    /** 16kHz 모노 PCM 에서 10ms 마다 음정(Hz, 무성은 0)을 읽는다. [ortLibrary] 는 받은 엔진 경로다. */
    @JvmStatic external fun estimate(
        ortLibrary: String,
        model: String,
        audio: FloatArray,
        chunkSeconds: Int,
        threshold: Float,
        onChunk: ChunkListener,
    ): FloatArray

    /** 조각을 추론하기 직전에 불린다. [index] 는 1부터다. */
    @Keep
    fun interface ChunkListener {
        fun onChunk(index: Int, count: Int)
    }
}
