package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.lerp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** 모양 하나를 이루는 점들. */
internal class Points(capacity: Int = 16) {
    private var xy = FloatArray(capacity * 2)

    var size = 0
        private set

    operator fun get(index: Int): Offset = Offset(xy[index * 2], xy[index * 2 + 1])

    fun add(point: Offset) {
        if (size * 2 == xy.size) xy = xy.copyOf(xy.size * 2)
        xy[size * 2] = point.x
        xy[size * 2 + 1] = point.y
        size++
    }

    fun addReversed(other: Points) {
        for (index in other.size - 1 downTo 0) add(other[index])
    }

    fun first(count: Int): Points = points(count) { this[it] }
}

internal inline fun points(count: Int, at: (Int) -> Offset): Points {
    val points = Points(count)
    repeat(count) { points.add(at(it)) }
    return points
}

/** x 와 y 를 번갈아 적는다. 같은 점을 두 번 적으면 그 자리가 뾰족해진다. */
internal fun pointsOf(vararg xy: Float): Points = points(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) }

/** 한쪽만 적은 모양에 위아래를 뒤집은 것을 이어 닫는다. 마지막 점은 두 쪽이 만나는 가운데다. */
internal fun mirrored(half: Points): Points = points(half.size * 2 - 1) {
    if (it < half.size) half[it] else half[half.size * 2 - 2 - it].let { point -> Offset(point.x, -point.y) }
}

internal fun direction(from: Offset, to: Offset): Offset = (to - from).let { it / max(it.getDistance(), 1e-6f) }

/** [from] 에서 [to] 로 갈 때의 오른쪽. */
internal fun aside(from: Offset, to: Offset): Offset = direction(from, to).let { Offset(-it.y, it.x) }

/** 가운데 선 [middle] 을 따라 굵기가 [from] 에서 [to] 로 줄어드는 팔다리. [bend] 가 1 보다 작으면 뿌리에서 빨리 가늘어진다. */
internal fun limb(middle: Points, from: Float, to: Float, bend: Float = 1f): Points {
    val last = middle.size - 1
    val outline = Points(middle.size * 2 + 1)
    val otherSide = Points(middle.size)
    for (index in 0..last) {
        val width = lerp(from, to, (index / last.toFloat()).pow(bend))
        val edge = aside(middle[max(0, index - 1)], middle[min(last, index + 1)]) * width
        outline.add(middle[index] + edge)
        otherSide.add(middle[index] - edge)
    }
    outline.add(middle[last] + direction(middle[last - 1], middle[last]) * to)
    outline.addReversed(otherSide)
    return outline
}

/** [start] 에서 [angle] 로 뻗은 다리의 관절들. [segments] 는 마디의 길이와 앞 마디에서 꺾인 각을 번갈아 적는다. */
internal fun joints(start: Offset, angle: Float, vararg segments: Float): Points {
    val joints = Points(segments.size / 2 + 1)
    var at = start
    var heading = angle
    joints.add(at)
    for (index in segments.indices step 2) {
        heading += segments[index + 1]
        at += polar(heading, segments[index])
        joints.add(at)
    }
    return joints
}

internal fun polar(angle: Float, length: Float): Offset = Offset(cos(angle) * length, sin(angle) * length)

/** 천천히 떠나 천천히 닿는 0 에서 1. */
internal fun ease(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}
