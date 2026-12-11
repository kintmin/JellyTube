package com.kintmin.data.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import okio.Path

/** 음원을 디코딩해 음정을 읽는 플랫폼 몫. 받은 파일을 둘 자리도 플랫폼이 정한다. */
internal interface PitchEstimator {

    /** 받은 엔진과 모델을 둘 자리. 백업에 실리지 않아야 한다. */
    val assetDir: Path

    /**
     * 받아야 하는 엔진. 앱에 엔진이 들어 있으면 null 이다.
     * 엔진이 배포되지 않은 기기면 [com.kintmin.domain.karaoke_pitch.model.KaraokePitchException.UnsupportedDevice] 를 던진다.
     */
    fun engineAsset(): ReleaseAsset?

    suspend fun estimate(
        audioFileFullPath: String,
        engine: Path?,
        model: Path,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack

    companion object {
        /** 조각 길이는 속도가 아니라 메모리로 정했다(docs/features/karaoke-pitch.md). */
        const val CHUNK_SECONDS = 10
        const val THRESHOLD = 0.25f

        /** RMVPE 의 프레임 간격(16kHz 에서 160샘플). */
        const val HOP_MS = 10
    }
}
