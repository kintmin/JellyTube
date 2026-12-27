package com.kintmin.presentation.component.audio_timeline

import com.kintmin.domain.audio_edit.model.AudioWaveform
import org.junit.Assert.assertEquals
import org.junit.Test

class WaveformBarPeakTest {

    private val originDurationMs = 1_000L

    /** 10칸짜리 파형에서 한 칸은 100ms 다. */
    private fun peaksOf(vararg values: Int) = values.toList()

    @Test
    fun `읽은 칸들 중 가장 큰 값을 쓴다`() {
        val peaks = peaksOf(10, 500, 20, 30, 40, 50, 60, 70, 80, 90)

        val peak = peaks.waveformBarPeak(
            fromSourceMs = 0,
            toSourceMs = 300,
            originDurationMs = originDurationMs,
        )

        assertEquals(500, peak)
    }

    @Test
    fun `구간이 전부 안 읽혔으면 읽지 않음을 돌려준다`() {
        val notRead = AudioWaveform.NOT_READ
        val peaks = peaksOf(10, 20, 30, notRead, notRead, notRead, 70, 80, 90, 100)

        val peak = peaks.waveformBarPeak(
            fromSourceMs = 300,
            toSourceMs = 600,
            originDurationMs = originDurationMs,
        )

        assertEquals(AudioWaveform.NOT_READ, peak)
    }

    /** 나눠 읽으면 한 막대 안에 읽은 칸과 안 읽은 칸이 섞인다. 읽은 것이 하나라도 있으면 그것을 그린다. */
    @Test
    fun `읽은 칸과 안 읽은 칸이 섞이면 읽은 값을 쓴다`() {
        val notRead = AudioWaveform.NOT_READ
        val peaks = peaksOf(notRead, 700, notRead, 10, 20, 30, 40, 50, 60, 70)

        val peak = peaks.waveformBarPeak(
            fromSourceMs = 0,
            toSourceMs = 300,
            originDurationMs = originDurationMs,
        )

        assertEquals(700, peak)
    }

    /** 무음은 0이고 읽지 않은 칸과 다르다 — 0은 높이 0 막대로, 읽지 않은 칸은 가는 선으로 간다. */
    @Test
    fun `무음으로 읽힌 칸은 읽지 않음과 구분된다`() {
        val notRead = AudioWaveform.NOT_READ
        val silent = peaksOf(0, 0, 0, notRead, notRead, notRead, 10, 20, 30, 40)

        val silentPeak = silent.waveformBarPeak(0, 300, originDurationMs)
        val unreadPeak = silent.waveformBarPeak(300, 600, originDurationMs)

        assertEquals(0, silentPeak)
        assertEquals(AudioWaveform.NOT_READ, unreadPeak)
    }

    @Test
    fun `원본 범위를 벗어난 구간도 칸 안으로 맞춘다`() {
        val peaks = peaksOf(10, 20, 30, 40, 50, 60, 70, 80, 90, 500)

        val peak = peaks.waveformBarPeak(
            fromSourceMs = 900,
            toSourceMs = 5_000,
            originDurationMs = originDurationMs,
        )

        assertEquals(500, peak)
    }
}
