package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.GrowthWaypoint
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth

/** 다음 생물까지 이보다 멀면 사이에 표지를 둔다. 한 번에 자라는 몇 cm 에 견줘 끝이 보이지 않는 길이다. */
private const val FAR_MILLIMETERS = 1_000
private const val QUARTERS = 4

/** 더 많이 맞혀도 방울은 이만큼만 보인다. 하나하나 보이지 않게 되고 기다리는 시간만 길어진다. */
private const val MAX_GULPS = 16

private const val FIRST_GULP_SECONDS = .55f
private const val SECONDS_PER_GULP = .115f
private const val MIN_GULPING_SECONDS = .4f
private const val MAX_GULPING_SECONDS = 1.5f

/** 방울이 들어가는 사이가 앞보다 이만큼씩 짧아진다. */
private const val QUICKENING = .93f

/** 마지막 방울이 들어가고 몸이 빛날 때까지. */
private const val BEFORE_GLOW_SECONDS = .2f

/** 지금 생물에서 다음 생물까지의 표지. 가까우면 없다. */
val SeaCreatureGrowth.waypoints: List<GrowthWaypoint>
    get() {
        val from = creature.metAtMillimeters
        val distance = (next?.metAtMillimeters ?: SeaCreatureGrowth.FULL_GROWN_MILLIMETERS) - from
        if (distance <= FAR_MILLIMETERS) return emptyList()
        return (1 until QUARTERS).map { GrowthWaypoint(from + distance * it / QUARTERS, quarters = it) }
    }

/**
 * 한 번을 마치고 맞힌 것이 방울이 되어 생물에게 하나씩 들어가는 차례. 그림과 소리가 이것으로 때를 맞춘다. 시각은 모두 시작부터 잰
 * 초다.
 */
class GrowthTimeline private constructor(val previous: SeaCreatureGrowth, val growth: SeaCreatureGrowth, hitCount: Int) {

    /** 방울이 하나씩 들어가는 때. */
    val gulps: List<Float> = run {
        val count = hitCount.coerceAtMost(MAX_GULPS)
        val gaps = generateSequence(1f) { it * QUICKENING }.take(count).toList()
        val total = (count * SECONDS_PER_GULP).coerceIn(MIN_GULPING_SECONDS, MAX_GULPING_SECONDS)
        gaps.dropLast(1).runningFold(FIRST_GULP_SECONDS) { at, gap -> at + gap / gaps.sum() * total }
    }

    /** 다 들어가 몸이 한 번 빛나는 때. */
    val glowAt: Float = gulps.last() + BEFORE_GLOW_SECONDS

    /** 이번에 지나온 표지. 여럿을 지났으면 마지막 것이다. */
    val passedWaypoint: GrowthWaypoint? =
        growth.waypoints.lastOrNull { it.millimeters in previous.lengthMillimeters + 1..growth.lengthMillimeters }

    companion object {
        /** 자란 것이 없거나 아직 읽지 못했으면 null 이다. */
        fun of(previous: SeaCreatureGrowth?, growth: SeaCreatureGrowth?, hitCount: Int): GrowthTimeline? =
            if (previous == null || growth == null || growth == previous) null else GrowthTimeline(previous, growth, hitCount)
    }
}
