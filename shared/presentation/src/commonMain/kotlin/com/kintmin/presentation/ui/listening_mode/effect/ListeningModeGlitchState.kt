package com.kintmin.presentation.ui.listening_mode.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kintmin.presentation.platform.effect.RainEffectGlitch
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/** 지금 보이는 깨진 띠. 띠 사이에는 null 이고, 그동안은 다시 그릴 것이 없어 깨지도 않는다. */
@Composable
fun rememberListeningModeGlitch(enabled: Boolean): RainEffectGlitch? {
    var current by remember { mutableStateOf<RainEffectGlitch?>(null) }
    LaunchedEffect(enabled) {
        current = null
        if (!enabled) return@LaunchedEffect
        val start = TimeSource.Monotonic.markNow()
        fun elapsedSeconds() = start.elapsedNow().inWholeMilliseconds / 1000.0
        while (true) {
            ListeningModeGlitchSchedule.nextBurst(elapsedSeconds()).forEach { band ->
                delay((band.startSeconds - elapsedSeconds()).seconds)
                current = band.glitch
                delay(band.durationSeconds.seconds)
                current = null
            }
        }
    }
    return current
}
