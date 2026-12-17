package com.kintmin.presentation.ui.listening_mode.effect

import com.kintmin.presentation.platform.effect.RainEffectGlitch
import kotlin.math.floor
import kotlin.random.Random

data class GlitchBand(
    val startSeconds: Double,
    val durationSeconds: Double,
    val glitch: RainEffectGlitch,
)

/** 글리치가 언제 어디서 터지는지. 같은 시각이면 늘 같은 답이다. */
object ListeningModeGlitchSchedule {
    /** 한 칸에 터지는 것은 많아야 한 번이다. 칸 양 끝을 비워 이웃 칸의 터짐과 붙지 않게 한다. */
    private const val SLOT_SECONDS = 3.0
    private const val SLOT_MARGIN_SECONDS = 0.6
    private const val BURST_CHANCE = 0.75
    private const val MAX_BANDS_PER_BURST = 3
    private const val BAND_SECONDS = 0.1
    private const val BAND_GAP_SECONDS = 0.22
    const val MAX_BAND_HEIGHT = 0.09f
    const val MAX_BAND_WIDTH = 0.4f
    private const val MAX_SHIFT = 0.05f

    /** [fromSeconds] 이후 처음 시작하는 터짐의 띠들. */
    fun nextBurst(fromSeconds: Double): List<GlitchBand> {
        var slot = floor(fromSeconds / SLOT_SECONDS).toLong()
        while (true) {
            val bands = burstIn(slot)
            if (bands.isNotEmpty() && bands.first().startSeconds >= fromSeconds) return bands
            slot++
        }
    }

    private fun burstIn(slot: Long): List<GlitchBand> {
        val random = Random(slot * 7_919L + 17L)
        if (random.nextDouble() >= BURST_CHANCE) return emptyList()
        val usable = SLOT_SECONDS - 2 * SLOT_MARGIN_SECONDS - MAX_BANDS_PER_BURST * (BAND_SECONDS + BAND_GAP_SECONDS)
        val start = slot * SLOT_SECONDS + SLOT_MARGIN_SECONDS + random.nextDouble() * usable
        val count = 1 + random.nextInt(MAX_BANDS_PER_BURST)
        return List(count) { i ->
            val height = 0.02f + random.nextFloat() * (MAX_BAND_HEIGHT - 0.02f)
            val width = 0.12f + random.nextFloat() * (MAX_BAND_WIDTH - 0.12f)
            val left = random.nextFloat() * (1f - width)
            val top = random.nextFloat() * (1f - height)
            GlitchBand(
                startSeconds = start + i * (BAND_SECONDS + BAND_GAP_SECONDS),
                durationSeconds = BAND_SECONDS,
                glitch = RainEffectGlitch(
                    top = top,
                    bottom = top + height,
                    left = left,
                    right = left + width,
                    shift = (random.nextFloat() * 2f - 1f) * MAX_SHIFT,
                    strength = 1f,
                ),
            )
        }
    }
}
