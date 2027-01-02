package com.kintmin.presentation.component.sea_creature

import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt

/** 방울 하나가 들어간 뒤 줄자가 그만큼 밀리는 데 걸리는 시간(초)의 어림. */
private const val SLIDE_SECONDS = .042f

/** 몸이 빛나고 부푼 것이 가라앉을 때까지. */
private const val SETTLING_SECONDS = 1.4f

/** 다 자라고 움직임이 그치는 때. */
internal val GrowthTimeline.settledAt: Float get() = glowAt + SETTLING_SECONDS

/** [seconds] 에 보이는 길이(mm). 방울이 들어갈 때마다 제 몫만큼 부드럽게 는다. */
internal fun GrowthTimeline.lengthAt(seconds: Float): Float {
    if (seconds >= settledAt) return growth.lengthMillimeters.toFloat()
    val eaten = gulps.sumOf { at -> if (seconds > at) 1.0 - exp((at - seconds) / SLIDE_SECONDS) else 0.0 }
    val grown = growth.lengthMillimeters - previous.lengthMillimeters
    return previous.lengthMillimeters + (grown * eaten / gulps.size).toFloat()
}

/** [seconds] 에 보이는 자란 만큼. 새로 만난 생물이면 만난 때의 길이보다 작게 그리지 않는다. */
internal fun GrowthTimeline.growthAt(seconds: Float): SeaCreatureGrowth =
    SeaCreatureGrowth(lengthAt(seconds).roundToInt().coerceAtLeast(growth.creature.metAtMillimeters))

/** 방울을 삼킬 때마다 몸이 부풀고, 다 삼키면 한 번 크게 부푼다. 몸에 곱할 배율이다. */
internal fun GrowthTimeline.swellAt(seconds: Float): Float {
    val gulping = gulps.sumOf { at -> ringing(seconds - at, height = .055, fade = 9f, sway = 16f) }
    return 1f + (gulping + ringing(seconds - glowAt, height = .13, fade = 4f, sway = 9f)).toFloat()
}

/** 한 번 튀었다가 흔들리며 가라앉는 움직임. */
internal fun ringing(since: Float, height: Double, fade: Float, sway: Float): Double =
    if (since <= 0) 0.0 else height * exp(-since * fade) * cos(since * sway)
