package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kintmin.domain.ear_training.model.Sea
import kotlin.math.sin
import kotlin.random.Random

/** 바다 하나의 물빛. [colors] 는 위에서 아래로, [light] 는 내려오는 빛의 세기다. */
private class Water(val colors: List<Color>, val light: Float)

private val SHALLOW = Water(listOf(Color(0xFF2F97A3), Color(0xFF17687C), Color(0xFF0B3B50)), light = .08f)
private val COAST = Water(listOf(Color(0xFF1D7793), Color(0xFF0F4B69), Color(0xFF072A42)), light = .06f)
private val OPEN = Water(listOf(Color(0xFF155F8C), Color(0xFF0B3A60), Color(0xFF051D36)), light = .044f)
private val DEEP = Water(listOf(Color(0xFF0F416D), Color(0xFF07264A), Color(0xFF020C1D)), light = .032f)

private val Sea.water: Water
    get() = when (this) {
        Sea.SHALLOW -> SHALLOW
        Sea.COAST -> COAST
        Sea.OPEN -> OPEN
        Sea.DEEP -> DEEP
    }

/** 이 바다에서 다음 바다로 내려가는 물빛. 차례로 이어 놓으면 얕은 바다부터 깊은 바다까지 끊기지 않는다. */
internal val Sea.descent: Brush
    get() {
        val below = Sea.entries.getOrNull(ordinal + 1)?.water?.middle ?: water.colors.last()
        return Brush.verticalGradient(listOf(water.middle, below))
    }

/** 이 바다의 수면에서 첫 [descent] 가 시작하는 물빛까지. 위에 얹으면 두 바다가 한 물로 이어진다. */
internal val Sea.approach: Brush
    get() = Brush.verticalGradient(listOf(water.colors.first(), water.middle, Sea.entries.first().water.middle))

private val Water.middle: Color get() = colors[1]

private const val RAYS = 5
private const val RAY_REACH = .92f
private const val DRIFT_FADE = .12f

/** 떠다니는 알갱이. [at] 은 자리의 너비와 높이에 대한 비율이고, 가까운 것이 크고 빠르다. */
private class Drift(val at: Offset, val size: Float, val sway: Float, val isNear: Boolean)

private val DRIFTS = Random(77).let { random ->
    List(64) { Drift(Offset(random.nextFloat(), random.nextFloat()), random.nextFloat(), random.nextFloat() * TAU, isNear = it % 4 == 0) }
}

internal fun SeaPen.water(sea: Sea) = scope.drawRect(Brush.verticalGradient(sea.water.colors))

/** 물속에 비스듬히 내려오는 빛과 떠다니는 알갱이. */
internal fun SeaPen.lightAndDrifts(sea: Sea, t: Float) {
    rays(sea.water.light, t)
    val tiny = with(scope) { .5f.dp.toPx() }
    val (width, height) = scope.size
    for (drift in DRIFTS) {
        val speed = if (drift.isNear) .03f else .016f
        val x = (drift.at.x - t * speed).mod(1f) * width
        val y = drift.at.y * height + sin(t * .5f + drift.sway) * tiny * 8
        val radius = tiny * if (drift.isNear) 1.8f + drift.size * 2 else .8f + drift.size
        // 바닥에서 뚝 끊기지 않고 아래의 물로 사라진다.
        val fade = ((height - y) / (height * DRIFT_FADE)).coerceIn(0f, 1f)
        dot(Offset(x, y), radius, Color(0xFFCFEEF5), alpha = .3f * fade)
    }
}

private fun SeaPen.rays(light: Float, t: Float) {
    val (width, height) = scope.size
    val fade = Brush.verticalGradient(listOf(Color(0xFFBEF0FF), Color(0x00BEF0FF)), endY = height * RAY_REACH)
    repeat(RAYS) { ray ->
        val left = width * (.02f + ray * .23f + .05f * sin(t * .19f + ray * 1.7f))
        val narrow = width * (.05f + .035f * sin(ray * 2.3f + t * .27f))
        val wide = narrow * 3.4f
        val alpha = light * (.65f + .35f * sin(t * .4f + ray * 2.1f))
        // 폭이 다른 셋을 겹쳐 가장자리를 부드럽게 한다.
        for (share in floatArrayOf(1f, .66f, .33f)) {
            val top = left + narrow * (1 - share) / 2
            val bottom = left - narrow * .8f - width * .2f + wide * (1 - share) / 2
            path.rewind()
            path.moveTo(top, 0f)
            path.lineTo(top + narrow * share, 0f)
            path.lineTo(bottom + wide * share, height * RAY_REACH)
            path.lineTo(bottom, height * RAY_REACH)
            path.close()
            scope.drawPath(path, fade, alpha, blendMode = BlendMode.Plus)
        }
    }
}
