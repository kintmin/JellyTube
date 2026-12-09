package com.kintmin.data.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchException
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import okio.FileSystem
import okio.Path

/** iOS 는 아직 분석하지 않는다. 진입점은 presentation 이 숨기고, 바인딩만 채운다. */
internal class IosPitchEstimator : PitchEstimator {

    override val assetDir: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY

    override val resultDir: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY

    override fun engineAsset(): ReleaseAsset? = throw KaraokePitchException.UnsupportedDevice(emptyList())

    override suspend fun estimate(
        audioFileFullPath: String,
        engine: Path?,
        model: Path,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack = throw KaraokePitchException.UnsupportedDevice(emptyList())
}
