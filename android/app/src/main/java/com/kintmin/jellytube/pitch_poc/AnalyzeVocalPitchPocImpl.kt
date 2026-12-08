package com.kintmin.jellytube.pitch_poc

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug
import android.os.SystemClock
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.presentation.port.AnalyzeVocalPitchPoc
import com.kintmin.presentation.port.model.PitchPocModel
import com.kintmin.presentation.port.model.PitchPocReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal class AnalyzeVocalPitchPocImpl(
    private val context: Context,
) : AnalyzeVocalPitchPoc {

    override suspend fun analyze(
        audioFileFullPath: String,
        model: PitchPocModel,
        onProgress: (String) -> Unit,
    ): Result<PitchPocReport> = withContext(Dispatchers.Default) {
        suspendRunCatching {
            val modelFile = File(context.getExternalFilesDir("models"), model.fileName)
            require(modelFile.exists()) { "모델 파일이 없습니다: ${modelFile.path}" }
            val (tempBefore, levelBefore) = battery()
            var peakPssKb = 0L
            coroutineScope {
                val sampler = launch {
                    while (isActive) {
                        peakPssKb = maxOf(peakPssKb, Debug.getPss())
                        delay(PSS_SAMPLE_MS)
                    }
                }
                onProgress("디코딩 중")
                val t0 = SystemClock.elapsedRealtime()
                val (pcm, rate) = decodeToMonoPcm(audioFileFullPath)
                val t1 = SystemClock.elapsedRealtime()
                onProgress("리샘플 중")
                val audio = RustPitch.resample(pcm, rate)
                val t2 = SystemClock.elapsedRealtime()
                onProgress("모델 로딩 중")
                val f0 = RustPitch.estimate(
                    ortLibrary = ORT_LIBRARY,
                    modelPath = modelFile.path,
                    audio = audio,
                    chunkSeconds = model.chunkSeconds,
                    threshold = model.voicedThreshold,
                ) { index, count -> onProgress("추론 $index/$count") }
                val t3 = SystemClock.elapsedRealtime()
                sampler.cancelAndJoin()
                val (tempAfter, levelAfter) = battery()
                val dumpFile = File(
                    requireNotNull(context.getExternalFilesDir("pitch_poc")),
                    "${model.name}_${System.currentTimeMillis()}.txt",
                )
                PitchPocReport(
                    f0Hz = f0,
                    hopMs = HOP_MS,
                    audioSeconds = audio.size.toDouble() / SAMPLE_RATE,
                    decodeMs = t1 - t0,
                    resampleMs = t2 - t1,
                    inferenceMs = t3 - t2,
                    peakPssMb = (peakPssKb / 1024).toInt(),
                    batteryTempBefore = tempBefore,
                    batteryTempAfter = tempAfter,
                    batteryLevelBefore = levelBefore,
                    batteryLevelAfter = levelAfter,
                    dumpFilePath = dumpFile.path,
                ).also { dump(model, it, dumpFile) }
            }
        }
    }

    private fun battery(): Pair<Float, Int> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return temp to level * 100 / scale
    }

    /** PC 의 compare.py 로 그대로 비교할 수 있게 f0 를 한 줄에 하나씩 남긴다. */
    private fun dump(model: PitchPocModel, report: PitchPocReport, file: File) {
        file.bufferedWriter().use { w ->
            w.appendLine("# model=${model.fileName} threshold=${model.voicedThreshold} chunk_s=${model.chunkSeconds} hop_ms=${report.hopMs}")
            w.appendLine("# audio_s=${report.audioSeconds} decode_ms=${report.decodeMs} resample_ms=${report.resampleMs} inference_ms=${report.inferenceMs}")
            w.appendLine("# peak_pss_mb=${report.peakPssMb} temp=${report.batteryTempBefore}->${report.batteryTempAfter}")
            w.appendLine("# battery=${report.batteryLevelBefore}->${report.batteryLevelAfter} cores=${Runtime.getRuntime().availableProcessors()}")
            for (v in report.f0Hz) w.appendLine(v.toString())
        }
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val HOP_MS = 10
        const val PSS_SAMPLE_MS = 200L

        /** onnxruntime-android AAR 이 싣는 라이브러리. 앱 라이브러리 폴더에 있어 이름만으로 열린다. */
        const val ORT_LIBRARY = "libonnxruntime.so"
    }
}
