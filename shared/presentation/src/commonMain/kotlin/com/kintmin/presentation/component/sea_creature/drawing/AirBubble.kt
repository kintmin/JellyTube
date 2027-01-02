package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val AIR = Color(0xFFE6F8FF)

/** 물속의 공기방울 하나. */
internal fun SeaPen.airBubble(at: Offset, radius: Float, alpha: Float = 1f) {
    val rim = Stroke(width = with(scope) { 1.dp.toPx() })
    dot(at, radius, AIR, alpha = .2f * alpha)
    scope.drawCircle(AIR, radius, at, alpha = .7f * alpha, style = rim)
    dot(at - Offset(radius, radius) * .36f, radius * .22f, AIR, alpha = .9f * alpha)
}
