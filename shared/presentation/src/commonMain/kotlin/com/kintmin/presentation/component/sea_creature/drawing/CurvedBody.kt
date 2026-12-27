package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.min

/** 등이 굽은 새우의 몸. [middle] 은 머리에서 꼬리까지의 가운데 선이고 [radii] 는 그 점마다의 반지름이다. */
internal class CurvedBody(private val middle: Points, private val radii: FloatArray) {
    private val last = middle.size - 1

    /** 머리가 0, 꼬리가 1 인 [s] 에서 등이 -1, 배가 1 인 [v] 만큼 벗어난 자리. */
    fun at(s: Float, v: Float): Offset {
        // 끝을 넘어간 자리는 앞뒤가 같은 점이 되어 옆 방향을 잃는다.
        val along = s.coerceIn(.01f, .99f)
        val index = segmentAt(along)
        val radius = lerp(radii[index], radii[index + 1], along * last - index)
        return middleAt(along) - aside(middleAt(along - .01f), middleAt(along + .01f)) * (radius * v)
    }

    private fun segmentAt(s: Float): Int = min(last - 1, (s * last).toInt())

    /** 가운데 선의 점을 모두 지나는 곡선(Catmull-Rom). */
    private fun middleAt(s: Float): Offset {
        val index = segmentAt(s)
        val f = s * last - index
        val a = middle[max(0, index - 1)]
        val b = middle[index]
        val c = middle[index + 1]
        val d = middle[min(last, index + 2)]
        return (b * 2f + (c - a) * f + (a * 2f - b * 5f + c * 4f - d) * (f * f) + (b * 3f - a - c * 3f + d) * (f * f * f)) * .5f
    }

    /** 등을 따라가는 가장자리. */
    fun back(from: Float, to: Float, steps: Int): Points = points(steps + 1) { at(lerp(from, to, it / steps.toFloat()), -1.02f) }

    /** 마디 끝의 이음매. */
    fun seam(s: Float): Points = points(4) {
        val bend = it / 1.5f - 1
        at(s - .02f * bend * bend, lerp(-.98f, 1f, it / 3f))
    }
}

/** 숨 쉴 때 배만 [lift] 만큼 오르내리는 가운데 선. */
internal fun breathing(rest: Points, lift: Float): Points = points(rest.size) { rest[it] + Offset(0f, max(0, it - 3) * lift) }
