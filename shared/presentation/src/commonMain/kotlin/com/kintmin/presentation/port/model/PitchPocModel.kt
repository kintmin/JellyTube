package com.kintmin.presentation.port.model

/**
 * 음정 PoC 에서 고르는 모델. 파일은 APK 에 넣지 않고 adb 로 앱의 외부 파일 폴더 models/ 에 둔다.
 * [voicedThreshold] 는 PC 실험에서 쓴 값이다(B2 는 노래에 맞춰 낮췄고, A1 은 모델 카드 기본값).
 * [chunkSeconds] 는 한 번에 추론하는 길이다(앞뒤 1초 문맥은 따로 붙는다). 짧을수록 중간 계산 메모리가 준다.
 * [separationOverlap] 이 0 이 아니면 먼저 SCNet 으로 보컬을 분리하고, 한 구간을 그 횟수만큼 겹쳐 처리한다.
 */
enum class PitchPocModel(
    val label: String,
    val fileName: String,
    val voicedThreshold: Float,
    val chunkSeconds: Int = 30,
    val separationOverlap: Int = 0,
) {
    Rmvpe("B2 · RMVPE", "rmvpe.onnx", 0.25f),
    RmvpeInt8("B2 · RMVPE int8", "rmvpe-int8.onnx", 0.25f),
    Rmvpe10s("B2 · RMVPE 10초", "rmvpe.onnx", 0.25f, chunkSeconds = 10),
    RmvpeInt8_10s("B2 · RMVPE int8 10초", "rmvpe-int8.onnx", 0.25f, chunkSeconds = 10),
    ScnetFcpe("A1 · SCNet + FCPE", "fcpe.onnx", 0.33f, separationOverlap = 2),
}
