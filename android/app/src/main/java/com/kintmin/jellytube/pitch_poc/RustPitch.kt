package com.kintmin.jellytube.pitch_poc

/** Android 와 iOS 가 같이 쓰는 Rust 음정 추출(poc/karaoke-pitch/native). */
internal object RustPitch {
    init {
        System.loadLibrary("jellytube_pitch")
    }

    /** [pcm] 을 16kHz 로 바꾼다. */
    @JvmStatic
    external fun resample(pcm: FloatArray, rateIn: Int): FloatArray

    /** [ortLibrary] 는 앱이 싣는 ONNX Runtime 공유 라이브러리다. 조각마다 [onChunk] 에 (몇 번째, 전체) 를 알린다. */
    @JvmStatic
    external fun estimate(
        ortLibrary: String,
        modelPath: String,
        audio: FloatArray,
        chunkSeconds: Int,
        threshold: Float,
        onChunk: ChunkListener,
    ): FloatArray

    fun interface ChunkListener {
        fun onChunk(index: Int, count: Int)
    }
}
