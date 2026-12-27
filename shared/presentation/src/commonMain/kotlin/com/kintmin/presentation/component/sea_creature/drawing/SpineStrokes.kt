package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val TAIL_RIDGE = pointsOf(-2f, 0f, 6f, 0f, 12f, 0f)

internal fun gradient(from: Offset, to: Offset, first: Color, last: Color): Brush = Brush.linearGradient(listOf(first, last), from, to)

/** 위에서 빛을 받는 둥근 몸. [widest] 는 몸이 가장 굵은 자리다. */
internal fun SeaPen.roundBody(body: SpineBody.Pose, back: Color, side: Color, underside: Color, belly: Color, widest: Float = 120f) {
    val light = Brush.verticalGradient(
        0f to back,
        .38f to side,
        .62f to underside,
        1f to belly,
        startY = body.skin(widest, -1f).y - 3,
        endY = body.skin(widest, 1f).y + 1,
    )
    fill(body.outline(), light)
}

internal fun SeaPen.tailFluke(body: SpineBody.Pose, turn: Float, rest: Points, edge: Color, middle: Color, ridge: Color) {
    val tail = body.fluke(24f, turn, rest)
    var top = tail[0].y
    var bottom = top
    for (index in 1 until tail.size) {
        top = min(top, tail[index].y)
        bottom = max(bottom, tail[index].y)
    }
    fill(tail, Brush.verticalGradient(listOf(edge, middle, edge), top, bottom))
    line(body.fluke(24f, turn, TAIL_RIDGE), ridge, width = .8f, alpha = .35f)
}

/** 등을 따라 걸리는 빛. */
internal fun SeaPen.rimLight(body: SpineBody.Pose, from: Float, to: Float, color: Color, width: Float = .8f, alpha: Float = .42f) =
    line(points(24) { lerp(from, to, it / 23f).let { x -> body.at(x, body.top(x) + width) } }, color, width, alpha)

/** 물결 사이로 내려와 등을 훑고 지나가는 빛. */
internal fun SeaPen.shimmer(body: SpineBody.Pose, t: Float, from: Float, span: Float, color: Color, alpha: Float) =
    fill(color, alpha, BlendMode.Plus) {
        repeat(7) { index ->
            val x = from + (index * 23.7f + t * 2.6f) % span
            val half = 11 + 4 * sin(index * 2 + t * .5f)
            val middle = -.72f + .2f * sin(index * 1.9f)
            fun ripple(f: Float, thickness: Float) =
                max(-.95f, middle + .16f * sin(f * 5 + index + t * .8f) + thickness * sin(f * PI.toFloat()))
            closed(body.band(x - half, x + half, { f, _ -> ripple(f, -.05f) }, { f, _ -> ripple(f, .07f) }, steps = 9))
        }
    }

/** 눈두덩과 눈동자, 눈에 비친 빛. */
internal fun SeaPen.whaleEye(at: Offset, radius: Float, socket: Color) {
    dot(at, radius * 1.65f, radius * 1.25f, socket, alpha = .85f)
    dot(at, radius, Color(0xFF070E14))
    dot(at + Offset(radius, -radius) * .33f, radius * .32f, Color(0xFFF0FAFD))
}

/** 물고기의 눈. [iris] 가 살갗보다 밝으면 눈만 도드라진다. */
internal fun SeaPen.fishEye(at: Offset, radius: Float, rim: Color, iris: Color) {
    dot(at, radius * 1.22f, radius * 1.14f, rim)
    dot(at, radius, iris)
    dot(at + Offset(radius * .08f, 0f), radius * .68f, Color(0xFF0D1117))
    dot(at + Offset(radius, -radius) * .28f, radius * .14f, Color(0xFFC3DAE0), alpha = .5f)
}

/** 살갗에 난 점. [v] 는 등이 -1, 배가 1 이다. */
internal class Speckle(val x: Float, val v: Float, val radius: Float)

internal fun speckles(
    seed: Int,
    count: Int,
    x: ClosedFloatingPointRange<Float>,
    v: ClosedFloatingPointRange<Float>,
    largest: Float,
): List<Speckle> {
    val random = Random(seed)
    return List(count) {
        Speckle(
            x = lerp(x.start, x.endInclusive, random.nextFloat()),
            v = lerp(v.start, v.endInclusive, random.nextFloat()),
            radius = lerp(largest / 4, largest, random.nextFloat() * random.nextFloat()),
        )
    }
}

internal fun SeaPen.speckle(body: SpineBody.Pose, speckles: List<Speckle>, color: Color, alpha: Float) =
    speckles.forEach { dot(body.skin(it.x, it.v), it.radius, it.radius * .7f, color, alpha) }
