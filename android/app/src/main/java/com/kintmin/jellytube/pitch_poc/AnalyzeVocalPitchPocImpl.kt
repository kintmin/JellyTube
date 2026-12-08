package com.kintmin.jellytube.pitch_poc

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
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
import java.nio.FloatBuffer
import kotlin.math.log2
import kotlin.math.pow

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
            val separatorFile = File(context.getExternalFilesDir("models"), SEPARATOR_FILE_NAME)
            require(modelFile.exists()) { "모델 파일이 없습니다: ${modelFile.path}" }
            require(model.separationOverlap == 0 || separatorFile.exists()) { "모델 파일이 없습니다: ${separatorFile.path}" }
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
                val audio: FloatArray
                val tDecoded: Long
                if (model.separationOverlap == 0) {
                    audio = decodeToMonoPcm(audioFileFullPath, SAMPLE_RATE)
                    tDecoded = SystemClock.elapsedRealtime()
                } else {
                    val (left, right) = decodeToStereoPcm(audioFileFullPath, SEPARATION_SAMPLE_RATE)
                    tDecoded = SystemClock.elapsedRealtime()
                    audio = separateVocals(separatorFile, left, right, model.separationOverlap, SAMPLE_RATE, onProgress)
                }
                val t1 = SystemClock.elapsedRealtime()
                onProgress("모델 로딩 중")
                val f0 = estimate(modelFile, audio, model, onProgress)
                val t2 = SystemClock.elapsedRealtime()
                sampler.cancelAndJoin()
                val (tempAfter, levelAfter) = battery()
                val dumpFile = File(
                    requireNotNull(context.getExternalFilesDir("pitch_poc")),
                    "${model.name}_${System.currentTimeMillis()}.txt",
                )
                PitchPocReport(
                    f0Hz = f0,
                    hopMs = HOP * 1000 / SAMPLE_RATE,
                    audioSeconds = audio.size.toDouble() / SAMPLE_RATE,
                    decodeMs = tDecoded - t0,
                    separationMs = t1 - tDecoded,
                    inferenceMs = t2 - t1,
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

    /** PC 의 pitch.py 와 같게 조각 + 앞뒤 1초 문맥으로 돌린다. */
    private fun estimate(
        modelFile: File,
        audio: FloatArray,
        model: PitchPocModel,
        onProgress: (String) -> Unit,
    ): FloatArray {
        val env = OrtEnvironment.getEnvironment()
        val bins = if (model.fileName.startsWith("fcpe")) FCPE_BINS else RMVPE_BINS
        val chunk = model.chunkSeconds * SAMPLE_RATE
        val frameCount = audio.size / HOP + 1
        val f0 = FloatArray(frameCount)
        OrtSession.SessionOptions().use { options ->
            env.createSession(modelFile.path, options).use { session ->
                val inputName = session.inputNames.first()
                val chunkCount = (audio.size + chunk - 1) / chunk
                for (index in 0 until chunkCount) {
                    onProgress("추론 ${index + 1}/$chunkCount")
                    val s = index * chunk
                    val a = maxOf(s - CONTEXT, 0)
                    val b = minOf(s + chunk + CONTEXT, audio.size)
                    val slice = audio.copyOfRange(a, b)
                    val salience = OnnxTensor.createTensor(env, FloatBuffer.wrap(slice), longArrayOf(1, slice.size.toLong()))
                        .use { input ->
                            session.run(mapOf(inputName to input)).use { result ->
                                @Suppress("UNCHECKED_CAST")
                                (result[0].value as Array<Array<FloatArray>>)[0]
                            }
                        }
                    val lo = (s - a) / HOP
                    val hi = lo + minOf(chunk, audio.size - s) / HOP
                    val k = s / HOP
                    val count = minOf(hi - lo, frameCount - k)
                    for (j in 0 until count) f0[k + j] = decode(salience[lo + j], model.voicedThreshold, bins)
                }
            }
        }
        return f0
    }

    /** 봉우리 주변 9칸의 salience 가중 평균(모델이 함께 내놓는 디코더). */
    private fun decode(salience: FloatArray, threshold: Float, bins: CentBins): Float {
        var peak = 0
        for (i in salience.indices) if (salience[i] > salience[peak]) peak = i
        if (salience[peak] <= threshold) return 0f
        var weightSum = 0.0
        var centsSum = 0.0
        for (i in maxOf(peak - 4, 0)..minOf(peak + 4, salience.size - 1)) {
            val w = maxOf(salience[i], 0f).toDouble()
            weightSum += w
            centsSum += w * (bins.first + bins.step * i)
        }
        val cents = centsSum / maxOf(weightSum, 1e-12)
        return (10.0 * 2.0.pow(cents / 1200.0)).toFloat()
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
            w.appendLine("# audio_s=${report.audioSeconds} decode_ms=${report.decodeMs} separation_ms=${report.separationMs} inference_ms=${report.inferenceMs}")
            w.appendLine("# peak_pss_mb=${report.peakPssMb} temp=${report.batteryTempBefore}->${report.batteryTempAfter}")
            w.appendLine("# battery=${report.batteryLevelBefore}->${report.batteryLevelAfter} cores=${Runtime.getRuntime().availableProcessors()}")
            for (v in report.f0Hz) w.appendLine(v.toString())
        }
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val HOP = 160
        const val CONTEXT = SAMPLE_RATE
        const val PSS_SAMPLE_MS = 200L
        const val SEPARATOR_FILE_NAME = "scnet-vocals.int8.onnx"

        /** RMVPE 칸은 32.70Hz 부터 20cent 간격. */
        val RMVPE_BINS = CentBins(1997.3794084376191, 20.0)

        /** FCPE 칸은 32.7Hz~1975.5Hz 를 cent 로 360 등분(양 끝 포함). */
        val FCPE_BINS = (1200 * log2(32.7 / 10)).let { first -> CentBins(first, (1200 * log2(1975.5 / 10) - first) / 359) }
    }

    private class CentBins(val first: Double, val step: Double)
}
