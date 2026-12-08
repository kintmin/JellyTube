package com.kintmin.presentation.port.model

/**
 * 음정 PoC 에서 고르는 모델. 파일은 APK 에 넣지 않고 adb 로 앱의 외부 파일 폴더 models/ 에 둔다.
 * [voicedThreshold] 는 PC 실험에서 노래에 맞춘 값이다(모델 카드의 기본값은 말소리용 0.35).
 */
enum class PitchPocModel(val label: String, val fileName: String, val voicedThreshold: Float) {
    Rmvpe("B2 · RMVPE", "rmvpe.onnx", 0.25f),
    RmvpeInt8("B2 · RMVPE int8", "rmvpe-int8.onnx", 0.25f),
}
