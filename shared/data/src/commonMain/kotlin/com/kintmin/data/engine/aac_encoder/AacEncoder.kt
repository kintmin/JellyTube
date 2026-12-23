package com.kintmin.data.engine.aac_encoder

/** 앱이 계산한 소리를 m4a 로 만든다. */
interface AacEncoder {

    /**
     * [render] 를 앞에서부터 이어 불러 [frameCount] 프레임을 [outputFileFullPath] 에 쓴다.
     * [render] 는 좌우를 번갈아 담는 버퍼를 요청받은 프레임 수만큼 채운다. 실패하거나 취소하면 쓰던 파일을 지운다.
     */
    suspend fun encode(
        outputFileFullPath: String,
        sampleRate: Int,
        frameCount: Long,
        render: (out: FloatArray, frameCount: Int) -> Unit,
    ): Result<Unit>
}
