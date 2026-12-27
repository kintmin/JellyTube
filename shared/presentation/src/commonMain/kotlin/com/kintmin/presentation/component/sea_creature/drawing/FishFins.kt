package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.sin

/** 등이나 배를 따라 선 지느러미. 살마다 뿌리와 끝이 있다. */
internal class EdgeFin(private val roots: Points, private val tips: Points) {

    fun outline(): Points = Points(roots.size * 2).also { outline ->
        repeat(roots.size) { outline.add(roots[it]) }
        outline.addReversed(tips)
    }

    inline fun forEachRay(draw: (root: Offset, tip: Offset) -> Unit) {
        for (index in 1 until size) draw(root(index), tip(index))
    }

    val size: Int get() = roots.size
    fun root(index: Int): Offset = roots[index]
    fun tip(index: Int): Offset = tips[index]
}

/** [from] 에서 [to] 까지, [height] 만큼 솟고 [lean] 만큼 뒤로 누운 지느러미. 끝이 [ripple] 만큼 좌우로 나부낀다. */
internal inline fun SpineBody.Pose.edgeFin(
    t: Float,
    from: Float,
    to: Float,
    isBack: Boolean,
    rays: Int,
    lean: Float,
    ripple: Float,
    height: (f: Float) -> Float,
): EdgeFin {
    val roots = Points(rays + 1)
    val tips = Points(rays + 1)
    val outward = if (isBack) -1 else 1
    for (ray in 0..rays) {
        val f = ray / rays.toFloat()
        val x = lerp(from, to, f)
        val edge = if (isBack) top(x) else bottom(x)
        val length = height(f)
        roots.add(at(x, edge - outward * 1.5f))
        tips.add(at(x - lean * length, edge + outward * length, ripple * sin(f * 9 - t * 5)))
    }
    return EdgeFin(roots, tips)
}

/** 좌우로 휘는 몸에서 이쪽으로 도는 마디는 밝고 저쪽으로 도는 마디는 어둡다. */
internal fun SeaPen.turnShade(body: SpineBody.Pose, light: Color, shade: Color) {
    val stops = Array(9) {
        val x = lerp(200f, 22f, it / 8f)
        val turned = body.turned(x) * .8f
        it / 8f to (if (turned > 0) light.copy(alpha = minOf(.42f, turned)) else shade.copy(alpha = minOf(.42f, -turned)))
    }
    fill(body.outline(), Brush.horizontalGradient(*stops, startX = body.at(200f, 0f).x, endX = body.at(22f, 0f).x))
}
