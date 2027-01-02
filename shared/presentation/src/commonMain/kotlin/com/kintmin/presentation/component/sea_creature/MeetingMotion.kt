package com.kintmin.presentation.component.sea_creature

import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.rule.MeetingTimeline
import kotlin.math.cos
import kotlin.math.exp

/** 이 박부터 한 박씩 걸러 다음 생물의 윤곽이 비친다. */
private const val FIRST_GLIMPSE_BEAT = 5
private const val DARKNESS = .62f

/** 지금 몸에 비치는 윤곽. */
internal fun MeetingTimeline.silhouetteAt(seconds: Float): SeaCreature {
    val beat = beatAt(seconds)
    val isGlimpse = beat >= FIRST_GLIMPSE_BEAT && (beat - FIRST_GLIMPSE_BEAT) % 2 == 0
    return if (seconds >= burstAt || isGlimpse) met else previous
}

/** 윤곽을 얼마나 밝히는지. 1 이면 몸의 색이 모두 빛에 잠긴다. */
internal fun MeetingTimeline.whitenessAt(seconds: Float): Float {
    val since = seconds - burstAt
    val whiteness = if (since < 0) pulseAt(seconds) * 1.5f + smoothstep((since + 1.15f) / .8f) else 1 - since / .45f
    return whiteness.coerceIn(0f, 1f)
}

/** 몸에 곱할 배율. 박마다 부풀다가 한 점으로 모였다가, 작게 나타나 한 번 크게 부풀고 제 크기로 앉는다. */
internal fun MeetingTimeline.bodyScaleAt(seconds: Float): Float {
    val since = seconds - burstAt
    if (since < 0) return (.82f + .16f * pulseAt(seconds)) * (1 - .9f * smoothstep((since + .25f) / .2f))
    // 새 바다가 열리고 이름이 나올 때 소리와 함께 한 번 더 부푼다.
    val sinceName = seconds - nameAt
    val again = if (seaAt != null && sinceName > 0) .07f * exp(-5 * sinceName) else 0f
    return 1 - .86f * exp(-4.2f * since) * cos(9 * since) + again
}

internal fun MeetingTimeline.darknessAt(seconds: Float): Float =
    DARKNESS * if (seconds < burstAt) smoothstep(seconds / 2.4f) else 1 - smoothstep((seconds - burstAt) / .5f)

/** 몸 뒤에서 번지는 빛의 반지름(몸 너비에 대한 비율)과 세기. */
internal fun MeetingTimeline.haloAt(seconds: Float): Pair<Float, Float> {
    val since = seconds - burstAt
    if (since >= 0) return .7f + .3f * slowing(since / .6f) to .1f + .5f * (1 - smoothstep(since / 2.4f))
    val swell = (beatAt(seconds) + 1f) / beats.size
    return .62f * (.7f + .5f * swell) to .1f + .34f * pulseAt(seconds) + .16f * smoothstep((since + 1.15f) / .8f)
}

private fun MeetingTimeline.beatAt(seconds: Float): Int = beats.indexOfLast { seconds >= it }

/** 박을 치는 순간 가장 세고 곧 가라앉는다. 뒤의 박일수록 세다. */
private fun MeetingTimeline.pulseAt(seconds: Float): Float {
    val beat = beatAt(seconds)
    return if (beat < 0) 0f else exp(-7 * (seconds - beats[beat])) * (beat + 1) / beats.size
}

/** 천천히 움직이기 시작해 천천히 멈춘다. */
internal fun smoothstep(progress: Float): Float = progress.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** 빠르게 움직이기 시작해 천천히 멈춘다. */
internal fun slowing(progress: Float): Float = (1 - progress.coerceIn(0f, 1f)).let { 1 - it * it * it }
