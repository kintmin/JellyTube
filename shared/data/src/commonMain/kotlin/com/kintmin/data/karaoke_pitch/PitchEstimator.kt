package com.kintmin.data.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import okio.Path

/** 음원을 디코딩해 음정을 읽는 플랫폼 몫. 받은 파일을 둘 자리도 플랫폼이 정한다. */
internal interface PitchEstimator {

    /** 받은 엔진과 모델을 둘 자리. 백업에 실리지 않아야 한다. */
    val assetDir: Path

    /** 곡마다의 분석 결과를 둘 자리. */
    val resultDir: Path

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
}
