package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** [size] 가 1 에 가까울수록 크고 빨리 오른다. */
private class Bubble(val from: Offset, val size: Float, val turn: Float, val bornAt: TimeMark) {
    val age: Float get() = bornAt.elapsedNow().toDouble(DurationUnit.SECONDS).toFloat()
}

private const val LIFE_SECONDS = 2.8f
private val APART = 70.milliseconds
private val AIR = Color(0xFFE6F8FF)

/** 한자리에서 나와 흔들리며 오르다 사라지는 공기방울. */
internal class RisingBubbles {
    private val bubbles = mutableListOf<Bubble>()

    /** [from] 에서 방울 [count] 개가 잇달아 떨어져 나온다. */
    fun blow(from: Offset, count: Int) {
        bubbles.removeAll { it.age > LIFE_SECONDS }
        val now = TimeSource.Monotonic.markNow()
        repeat(count) { bubbles += Bubble(from, size = Random.nextFloat(), turn = Random.nextFloat() * TAU, bornAt = now + APART * it) }
    }

    fun draw(pen: SeaPen) {
        val unit = with(pen.scope) { 1.dp.toPx() }
        val rim = Stroke(width = unit)
        for (bubble in bubbles) {
            val age = bubble.age
            if (age !in 0f..LIFE_SECONDS) continue
            val f = age / LIFE_SECONDS
            val rise = (90 + bubble.size * 70) * (age - (1 - exp(-4 * age)) / 4)
            val swing = (2 + bubble.size * 5) * sin(age * (6 - bubble.size * 2) + bubble.turn) * min(1f, age * 2)
            val at = bubble.from + Offset(swing, -rise) * unit
            val radius = (2 + bubble.size * 5) * min(1f, age * 7) * (1 + .3f * f) * unit
            val alpha = 1 - f * f
            pen.dot(at, radius, AIR, alpha = .2f * alpha)
            pen.scope.drawCircle(AIR, radius, at, alpha = .7f * alpha, style = rim)
            pen.dot(at - Offset(radius, radius) * .36f, radius * .22f, AIR, alpha = .9f * alpha)
        }
    }
}
