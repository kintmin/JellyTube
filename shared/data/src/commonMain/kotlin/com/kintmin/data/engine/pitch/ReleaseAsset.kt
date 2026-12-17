package com.kintmin.data.engine.pitch

/** `ort` Release 에 올린 파일 하나. 받은 파일은 [sha256] 과 대조한다. */
internal data class ReleaseAsset(
    val name: String,
    val sha256: String,
    val sizeBytes: Long,
) {

    val url: String get() = "https://github.com/kintmin/jellytube-releases/releases/download/ort/$name"

    companion object {

        /** 엔진과 같은 ONNX Runtime 버전으로 변환해야 축소 빌드가 읽는다. */
        val MODEL = ReleaseAsset(
            name = "1.30.0-rmvpe-int8.ort",
            sha256 = "e02093030e1ff73ecb8621155507fcca754c56851362e35c32ac7da765e9e4b9",
            sizeBytes = 101_118_400,
        )
    }
}
