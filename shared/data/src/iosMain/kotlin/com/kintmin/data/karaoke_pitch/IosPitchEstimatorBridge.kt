package com.kintmin.data.karaoke_pitch

/**
 * Swift 가 구현한다. 음정은 Rust 의 C 함수(`jt_pitch_*`)가 읽는다 — Kotlin 이 cinterop 으로 부르면 Windows 에서
 * iOS 컴파일이 통째로 꺼진다. 조각 길이·문턱값은 Kotlin 이 정해 넘긴다.
 */
interface IosPitchEstimatorBridge {
    /** 음원을 모노로 디코딩해 10ms 마다 음정(Hz, 무성은 0)을 읽는다. 끝날 때까지 부른 스레드를 붙잡는다. */
    fun estimatePitch(
        audioFilePath: String,
        modelPath: String,
        chunkSeconds: Int,
        threshold: Float,
        listener: IosPitchEstimateListener,
    ): IosPitchEstimateResult
}

/** 함수 타입 대신 인터페이스로 두어 Swift 시그니처가 원시 타입으로 남게 한다. 부른 스레드에서 불린다. */
interface IosPitchEstimateListener {
    /** 거짓이면 디코딩이나 남은 조각을 멈추고 실패로 끝난다. */
    fun shouldContinuePitch(): Boolean

    /** 조각을 추론하기 직전에 불린다. [index] 는 1부터다. */
    fun onPitchChunk(index: Int, count: Int)
}

/** 실패하면 [f0] 이 null 이고 [message] 에 까닭이 있다. */
class IosPitchEstimateResult(
    val f0: FloatArray?,
    val decodeFailed: Boolean,
    val message: String?,
)
