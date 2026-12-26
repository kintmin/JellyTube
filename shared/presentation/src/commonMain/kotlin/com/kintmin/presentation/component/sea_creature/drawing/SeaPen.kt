package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.util.lerp
import kotlin.math.PI

internal const val TAU = 2 * PI.toFloat()

/** 바다 생물을 그리는 붓. 한 장에 모양이 수십 개라 [path] 하나를 비워 가며 다시 쓴다. */
internal class SeaPen(val scope: DrawScope, val path: Path) {

    fun fill(points: Points, brush: Brush, alpha: Float = 1f) {
        path.rewind()
        path.closed(points)
        scope.drawPath(path, brush, alpha)
    }

    fun fill(points: Points, color: Color, alpha: Float = 1f) = fill(color, alpha) { closed(points) }

    inline fun fill(color: Color, alpha: Float = 1f, blendMode: BlendMode = BlendMode.SrcOver, shapes: Path.() -> Unit) {
        path.rewind()
        path.shapes()
        scope.drawPath(path, color, alpha, blendMode = blendMode)
    }

    fun line(points: Points, color: Color, width: Float, alpha: Float = 1f) = lines(color, width, alpha) { open(points) }

    inline fun lines(color: Color, width: Float, alpha: Float = 1f, shapes: Path.() -> Unit) {
        path.rewind()
        path.shapes()
        scope.drawPath(path, color, alpha, Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun dot(at: Offset, rx: Float, ry: Float, color: Color, alpha: Float = 1f, blendMode: BlendMode = BlendMode.SrcOver) =
        scope.drawOval(color, Offset(at.x - rx, at.y - ry), Size(rx * 2, ry * 2), alpha, blendMode = blendMode)

    fun dot(at: Offset, radius: Float, color: Color, alpha: Float = 1f, blendMode: BlendMode = BlendMode.SrcOver) =
        scope.drawCircle(color, radius, at, alpha, blendMode = blendMode)

    fun dot(at: Offset, radius: Float, brush: Brush) = scope.drawCircle(brush, radius, at)

    /** 관절로 꺾이는 다리. 마디마다 굵기가 [from] 에서 [to] 로 준다. */
    fun leg(joints: Points, color: Color, from: Float, to: Float) {
        val last = joints.size - 2
        for (index in 0..last) {
            scope.drawLine(color, joints[index], joints[index + 1], lerp(from, to, index / last.toFloat()), StrokeCap.Round)
        }
    }

    /** 둘레를 밝히는 빛. */
    fun glow(at: Offset, radius: Float, color: Color, alpha: Float) {
        val light = Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            .35f to color.copy(alpha = alpha * .4f),
            1f to color.copy(alpha = 0f),
            center = at,
            radius = radius,
        )
        scope.drawCircle(light, radius, at, blendMode = BlendMode.Plus)
    }

    /** 번져 나가는 소리. 각은 오른쪽이 0 이고 시계 방향으로 는다. */
    fun wave(at: Offset, radius: Float, from: Float, to: Float, color: Color, width: Float, alpha: Float) = scope.drawArc(
        color = color,
        startAngle = from * DEGREES,
        sweepAngle = (to - from) * DEGREES,
        useCenter = false,
        topLeft = Offset(at.x - radius, at.y - radius),
        size = Size(radius * 2, radius * 2),
        alpha = alpha,
        style = Stroke(width, cap = StrokeCap.Round),
        blendMode = BlendMode.Plus,
    )

    /** [to] 로 옮겨 [radians] 만큼 돌리고 [scale] 배로 키운 자리에서 그린다. */
    fun moved(to: Offset = Offset.Zero, radians: Float = 0f, scale: Float = 1f, block: () -> Unit) = scope.withTransform({
        translate(to.x, to.y)
        rotateRad(radians, Offset.Zero)
        scale(scale, scale, Offset.Zero)
    }) { block() }
}

private const val DEGREES = 360 / TAU

/** 점 사이의 가운데를 잇는 부드러운 닫힌 모양. */
internal fun Path.closed(points: Points) {
    val last = points[points.size - 1]
    moveTo((last.x + points[0].x) / 2, (last.y + points[0].y) / 2)
    for (index in 0 until points.size) curve(points[index], points[(index + 1) % points.size])
    close()
}

/** 첫 점에서 끝 점까지 부드럽게 잇는 선. */
internal fun Path.open(points: Points) {
    moveTo(points[0].x, points[0].y)
    for (index in 1 until points.size - 1) curve(points[index], points[index + 1])
    lineTo(points[points.size - 1].x, points[points.size - 1].y)
}

/** [from] 에서 [through] 쪽으로 휘어 [to] 에 닿는 짧은 선. */
internal fun Path.stroke(from: Offset, through: Offset, to: Offset) {
    moveTo(from.x, from.y)
    curve(through, to)
    lineTo(to.x, to.y)
}

internal fun Path.triangle(a: Offset, b: Offset, c: Offset) {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    close()
}

private fun Path.curve(through: Offset, next: Offset) =
    quadraticTo(through.x, through.y, (through.x + next.x) / 2, (through.y + next.y) / 2)
