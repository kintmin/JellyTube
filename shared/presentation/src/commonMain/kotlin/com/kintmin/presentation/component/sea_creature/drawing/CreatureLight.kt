package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.withSaveLayer

private val LIGHT = Color(0xFFEAFAFF)
private val HALO = Color(0xFFBEF0FF)
private val NIGHT = Color(0xFF020814)

/** 몸을 빛으로 물들이는 물감. 한 번 만들어 거듭 쓴다. */
internal fun bodyLight() = Paint().apply { colorFilter = ColorFilter.tint(LIGHT, BlendMode.SrcIn) }

/** [drawBody] 의 모양 그대로 [light] 로 밝힌다. 따로 모아 물들이지 않으면 겹친 자리가 더 밝다. */
internal inline fun SeaPen.lit(light: Paint, alpha: Float, drawBody: () -> Unit) {
    if (alpha <= 0) return
    light.alpha = alpha.coerceAtMost(1f)
    scope.drawContext.canvas.withSaveLayer(scope.size.toRect(), light) { drawBody() }
}

/** 생물의 뒤에서 번지는 빛. */
internal fun SeaPen.halo(at: Offset, radius: Float, alpha: Float) = glow(at, radius, HALO, alpha)

/** 생물에게서 퍼지는 고리. */
internal fun SeaPen.ring(at: Offset, radius: Float, width: Float, alpha: Float) =
    scope.drawCircle(LIGHT, radius, at, alpha = alpha, style = Stroke(width))

/** 생물만 보이게 물을 어둡게 가린다. */
internal fun SeaPen.darken(alpha: Float) = scope.drawRect(NIGHT, alpha = alpha)

/** 온 화면이 한 번 밝아진다. */
internal fun SeaPen.flash(alpha: Float) = scope.drawRect(LIGHT, alpha = alpha)
