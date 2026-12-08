package com.kintmin.jellytube.pitch_poc

import be.tarsos.dsp.resample.Resampler

/** 모노 PCM 을 [targetSampleRate] 로 바꾼다. 청크를 이어 넣을 수 있게 [Resampler] 상태를 유지한다. */
internal class MonoResampler(
    sourceSampleRate: Int,
    targetSampleRate: Int,
) {
    private val factor = targetSampleRate.toDouble() / sourceSampleRate
    private val resampler = Resampler(true, factor, factor)

    fun resample(input: FloatArray): FloatArray {
        if (input.isEmpty()) return input
        // 여유를 두지 않으면 보간 결과가 잘린다.
        val output = FloatArray((input.size * factor).toInt() + PADDING)
        var consumed = 0
        var produced = 0
        while (consumed < input.size && produced < output.size) {
            val result = resampler.process(
                factor, input, consumed, input.size - consumed, false, output, produced, output.size - produced,
            )
            if (result.inputSamplesConsumed == 0 && result.outputSamplesGenerated == 0) break
            consumed += result.inputSamplesConsumed
            produced += result.outputSamplesGenerated
        }
        return output.copyOf(produced)
    }

    private companion object {
        const val PADDING = 64
    }
}
