package com.kintmin.domain.melody_studio.port

/** 음원 하나를 원하는 자리부터 읽는다. 여러 스레드에서 불러도 된다. */
interface MelodyPcm {

    val sampleRate: Int

    /** 다 풀기 전에는 지금까지 푼 길이다. */
    val durationMs: Long

    /**
     * [startFrame] 부터 [frameCount] 프레임을 좌우를 번갈아 [out] 의 앞에서부터 덮어쓴다.
     * 음원에 없는 자리와 아직 풀지 않은 자리는 0 으로 채운다. 닫혔거나 읽지 못하면 던진다.
     */
    fun read(startFrame: Long, out: FloatArray, frameCount: Int)
}
