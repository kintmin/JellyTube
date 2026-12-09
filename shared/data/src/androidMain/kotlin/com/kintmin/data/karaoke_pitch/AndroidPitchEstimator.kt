package com.kintmin.data.karaoke_pitch

import android.content.Context
import android.os.Build
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchException
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.Path
import okio.Path.Companion.toOkioPath

internal class AndroidPitchEstimator(context: Context) : PitchEstimator {

    override val assetDir: Path = context.noBackupFilesDir.toOkioPath() / DIR_NAME


    override fun engineAsset(): ReleaseAsset =
        Build.SUPPORTED_ABIS.firstNotNullOfOrNull(ENGINES::get)
            ?: throw KaraokePitchException.UnsupportedDevice(Build.SUPPORTED_ABIS.toList())

    override suspend fun estimate(
        audioFileFullPath: String,
        engine: Path?,
        model: Path,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack = withContext(Dispatchers.Default) {
        onProgress(KaraokePitchProgress.Decoding)
        val pcm = try {
            decodeMonoPcm(audioFileFullPath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw KaraokePitchException.DecodeFailed(e)
        }
        val audio = PitchNative.resample(pcm.samples, pcm.sampleRate)
        val context = coroutineContext
        // 취소되면 콜백이 던진 예외로 Rust 가 남은 조각을 건너뛰고 그 예외가 여기로 돌아온다.
        val f0 = PitchNative.estimate(
            ortLibrary = engine!!.toString(),
            model = model.toString(),
            audio = audio,
            chunkSeconds = CHUNK_SECONDS,
            threshold = THRESHOLD,
        ) { index, count ->
            context.ensureActive()
            onProgress(KaraokePitchProgress.Analyzing(done = index - 1, total = count))
        }
        PitchTrack(f0, HOP_MS)
    }

    private companion object {
        const val DIR_NAME = "karaoke_pitch"

        /** 조각 길이는 속도가 아니라 메모리로 정했다(docs/experiments/karaoke-pitch.md). */
        const val CHUNK_SECONDS = 10
        const val THRESHOLD = 0.25f

        /** RMVPE 의 프레임 간격(16kHz 에서 160샘플). */
        const val HOP_MS = 10

        /** `ort.yml` 이 `ort` Release 에 올린 엔진. 이름 앞부분은 `ort/build.sh id` 다. */
        val ENGINES = mapOf(
            "arm64-v8a" to ReleaseAsset(
                name = "1.30.0-cdc72aca7c6a-libonnxruntime-arm64-v8a.so",
                sha256 = "62e1be8d1ab8392971fdae36340478e99131149eae378fab2058684e0728d709",
                sizeBytes = 7_351_416,
            ),
            "armeabi-v7a" to ReleaseAsset(
                name = "1.30.0-cdc72aca7c6a-libonnxruntime-armeabi-v7a.so",
                sha256 = "c87fb18fff8af47a3b5df0021d67889aa9806fd23610a99aea8e01533b90af84",
                sizeBytes = 4_401_452,
            ),
        )
    }
}
