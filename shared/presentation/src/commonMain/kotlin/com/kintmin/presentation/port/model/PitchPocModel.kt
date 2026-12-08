package com.kintmin.presentation.port.model

/**
 * 음정 PoC 에서 고르는 모델. 파일은 APK 에 넣지 않고 adb 로 앱의 외부 파일 폴더 models/ 에 둔다.
 * [chunkSeconds] 가 짧을수록 중간 계산 메모리가 준다(앞뒤 1초 문맥은 따로 붙는다).
 */
enum class PitchPocModel(
    val label: String,
    val fileName: String,
    val voicedThreshold: Float,
    val chunkSeconds: Int,
) {
    RmvpeInt8_10s("RMVPE int8 10초 (Rust)", "rmvpe-int8.onnx", 0.25f, chunkSeconds = 10),
}
