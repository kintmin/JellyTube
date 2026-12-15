package com.kintmin.data.engine.pitch

import com.kintmin.data.bridge.IosPitchEstimateListener
import com.kintmin.data.bridge.IosPitchEstimatorBridge
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchException
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okio.Path

internal class IosPitchEstimator(
    private val bridge: IosPitchEstimatorBridge,
    override val assetDir: Path,
) : PitchEstimator {

    /** 실행 중에 받은 네이티브 코드를 열 수 없어 엔진은 앱에 정적으로 링크돼 있다. */
    override fun engineAsset(): ReleaseAsset? = null

    override suspend fun estimate(
        audioFileFullPath: String,
        engine: Path?,
        model: Path,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack = withContext(Dispatchers.Default) {
        onProgress(KaraokePitchProgress.Decoding)
        val context = coroutineContext
        val result = bridge.estimatePitch(
            audioFilePath = audioFileFullPath,
            modelPath = model.toString(),
            chunkSeconds = PitchEstimator.CHUNK_SECONDS,
            threshold = PitchEstimator.THRESHOLD,
            listener = object : IosPitchEstimateListener {
                override fun shouldContinuePitch(): Boolean = context.isActive

                override fun onPitchChunk(index: Int, count: Int) {
                    onProgress(KaraokePitchProgress.Analyzing(done = index - 1, total = count))
                }
            },
        )
        // 취소로 멈췄으면 그 실패 대신 취소로 끝낸다.
        context.ensureActive()
        val f0 = result.f0
        when {
            f0 != null -> PitchTrack(f0, PitchEstimator.HOP_MS)
            result.decodeFailed -> throw KaraokePitchException.DecodeFailed(IllegalStateException(result.message))
            else -> throw IllegalStateException(result.message)
        }
    }
}
