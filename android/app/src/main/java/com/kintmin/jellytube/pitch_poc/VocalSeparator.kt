package com.kintmin.jellytube.pitch_poc

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * PC 의 separate.py(scnet) 를 옮긴 것: 44.1kHz 스테레오에서 SCNet 으로 보컬만 남겨 [targetSampleRate] 모노로 돌려준다.
 * 모델은 출력에서 보컬 4채널만 잘라 낸 scnet-vocals.int8.onnx 다(원본 16채널을 받으면 구간마다 62MB 를 복사한다).
 * [overlap] 은 한 구간이 몇 번 겹쳐 처리되는지다(PC 의 scnet=4, scnet2=2).
 */
internal suspend fun separateVocals(
    modelFile: File,
    left: ShortArray,
    right: ShortArray,
    overlap: Int,
    targetSampleRate: Int,
    onProgress: (String) -> Unit,
): FloatArray {
    val length = left.size
    var sum = 0.0
    var squares = 0.0
    for (i in 0 until length) {
        val m = (left[i] + right[i]) / (2.0 * SHORT_SCALE)
        sum += m
        squares += m * m
    }
    val mean = sum / length
    val std = sqrt(squares / length - mean * mean)

    val step = CHUNK / overlap
    val border = CHUNK - step
    val pad = if (length > 2 * border) border else 0
    val total = length + 2 * pad
    fun sample(channel: ShortArray, p: Int): Float {
        var q = p - pad
        if (q < 0) q = -q
        if (q >= length) q = 2 * (length - 1) - q
        return ((channel[q] / SHORT_SCALE - mean) / std).toFloat()
    }
    val starts = (0..maxOf(total - CHUNK, 0) step step).toMutableList()
    if (starts.last() + CHUNK < total) starts += starts.last() + step

    val out = FloatArray(total)
    val count = FloatArray(total)
    val env = OrtEnvironment.getEnvironment()
    val input = ByteBuffer.allocateDirect(4 * BINS * MODEL_FRAMES * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    val segment = Array(2) { FloatArray(CHUNK) }
    val fft = Fft(N_FFT)
    val re = DoubleArray(N_FFT)
    val im = DoubleArray(N_FFT)
    val vocals = FloatArray(CHUNK)
    val ola = FloatArray(N_FFT + STFT_HOP * (FRAMES - 1))
    val fade = CHUNK / 10

    OrtSession.SessionOptions().use { options ->
        env.createSession(modelFile.path, options).use { session ->
            val inputName = session.inputNames.first()
            for ((k, s) in starts.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress("분리 ${k + 1}/${starts.size}")
                val n = minOf(CHUNK, total - s)
                for ((c, channel) in listOf(left, right).withIndex()) {
                    val seg = segment[c]
                    for (i in 0 until n) seg[i] = sample(channel, s + i)
                    // numpy pad: 반 넘게 남으면 반사, 아니면 0
                    for (i in n until CHUNK) seg[i] = if (n > CHUNK / 2) seg[n - 2 - (i - n)] else 0f
                }

                // 474 칸 뒤의 남는 프레임은 할당 때의 0 그대로 둔다
                for (c in 0..1) {
                    for (t in 0 until FRAMES) {
                        for (j in 0 until N_FFT) {
                            // center=True: 앞뒤 n_fft/2 를 반사로 채운 뒤 자른다
                            var src = t * STFT_HOP + j - N_FFT / 2
                            if (src < 0) src = -src
                            if (src >= CHUNK) src = 2 * (CHUNK - 1) - src
                            re[j] = segment[c][src].toDouble()
                            im[j] = 0.0
                        }
                        fft.transform(re, im)
                        for (f in 0 until BINS) {
                            input.put(((2 * c) * BINS + f) * MODEL_FRAMES + t, (re[f] / NORM).toFloat())
                            input.put(((2 * c + 1) * BINS + f) * MODEL_FRAMES + t, (im[f] / NORM).toFloat())
                        }
                    }
                }

                val y = OnnxTensor.createTensor(env, input, longArrayOf(1, 4, BINS.toLong(), MODEL_FRAMES.toLong()))
                    .use { tensor ->
                        session.run(mapOf(inputName to tensor)).use { result -> (result[0] as OnnxTensor).floatBuffer }
                    }

                // 두 채널의 스펙트럼 평균을 역변환한다 — 선형이라 채널별 역변환 뒤 평균과 같다
                ola.fill(0f)
                for (t in 0 until FRAMES) {
                    for (f in 0 until BINS) {
                        val r = (y[(0 * BINS + f) * MODEL_FRAMES + t] + y[(2 * BINS + f) * MODEL_FRAMES + t]) / 2.0
                        val i = (y[(1 * BINS + f) * MODEL_FRAMES + t] + y[(3 * BINS + f) * MODEL_FRAMES + t]) / 2.0
                        re[f] = r
                        im[f] = -i // 켤레를 넣고 정방향 FFT 하면 역변환이 된다
                        if (f in 1 until N_FFT / 2) {
                            re[N_FFT - f] = r
                            im[N_FFT - f] = i
                        }
                    }
                    fft.transform(re, im)
                    for (j in 0 until N_FFT) ola[t * STFT_HOP + j] += (re[j] / N_FFT * NORM).toFloat()
                }
                for (i in 0 until CHUNK) {
                    // 사각 창이라 겹친 프레임 수로 나누면 된다
                    val p = N_FFT / 2 + i
                    val frames = (minOf(p / STFT_HOP, FRAMES - 1) - maxOf(Math.floorDiv(p - N_FFT, STFT_HOP) + 1, 0) + 1).coerceAtLeast(1)
                    vocals[i] = ola[p] / frames
                }

                for (i in 0 until n) {
                    var w = 1f
                    if (k > 0 && i < fade) w = i / (fade - 1f)
                    if (k < starts.size - 1 && i >= CHUNK - fade) w = 1f - (i - (CHUNK - fade)) / (fade - 1f)
                    out[s + i] += vocals[i] * w
                    count[s + i] += w
                }
            }
        }
    }

    // 평균(DC)은 되돌리지 않는다 — PC 와 같다
    val resampler = MonoResampler(SAMPLE_RATE, targetSampleRate)
    val chunks = mutableListOf<FloatArray>()
    var pos = 0
    while (pos < length) {
        val size = minOf(SAMPLE_RATE, length - pos)
        chunks += resampler.resample(FloatArray(size) { out[pad + pos + it] / maxOf(count[pad + pos + it], 1e-8f) * std.toFloat() })
        pos += size
    }
    val result = FloatArray(chunks.sumOf { it.size })
    var p = 0
    for (c in chunks) {
        c.copyInto(result, p)
        p += c.size
    }
    return result
}

/** 제자리 복소 FFT(정방향, e^-i). */
private class Fft(private val n: Int) {
    private val levels = Integer.numberOfTrailingZeros(n)
    private val cosTable = DoubleArray(n / 2) { cos(2 * PI * it / n) }
    private val sinTable = DoubleArray(n / 2) { sin(2 * PI * it / n) }
    private val reversed = IntArray(n) { Integer.reverse(it) ushr (32 - levels) }

    fun transform(re: DoubleArray, im: DoubleArray) {
        for (i in 0 until n) {
            val j = reversed[i]
            if (j > i) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var size = 2
        while (size <= n) {
            val half = size / 2
            val tableStep = n / size
            var i = 0
            while (i < n) {
                var k = 0
                for (j in i until i + half) {
                    val l = j + half
                    val tre = re[l] * cosTable[k] + im[l] * sinTable[k]
                    val tim = -re[l] * sinTable[k] + im[l] * cosTable[k]
                    re[l] = re[j] - tre
                    im[l] = im[j] - tim
                    re[j] += tre
                    im[j] += tim
                    k += tableStep
                }
                i += size
            }
            size *= 2
        }
    }
}

internal const val SEPARATION_SAMPLE_RATE = 44_100
private const val SAMPLE_RATE = SEPARATION_SAMPLE_RATE

/** 모델이 받는 11초 구간(입력 476 프레임에 맞춘 길이). */
private const val CHUNK = 485_100
private const val N_FFT = 4096
private const val STFT_HOP = 1024
private const val BINS = N_FFT / 2 + 1
private const val FRAMES = 1 + CHUNK / STFT_HOP
private const val MODEL_FRAMES = 476

/** normalized STFT 의 sqrt(n_fft). */
private const val NORM = 64.0
