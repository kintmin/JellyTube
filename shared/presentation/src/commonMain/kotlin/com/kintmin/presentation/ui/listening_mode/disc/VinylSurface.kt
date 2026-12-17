package com.kintmin.presentation.ui.listening_mode.disc

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.ui.listening_mode.vinylDisc
import com.kintmin.presentation.ui.listening_mode.vinylGroove
import com.kintmin.presentation.ui.listening_mode.vinylGrooveFaint
import com.kintmin.presentation.ui.listening_mode.vinylRim
import com.kintmin.presentation.ui.listening_mode.vinylSheen

/** 홈 사이 간격. 실제 판보다 훨씬 성기지만 이 크기에서 결로 읽히는 간격이다. */
private val GROOVE_SPACING = 2.5.dp

/** 빛 반사가 걸치는 각도. 위쪽 사선과 그 맞은편 두 줄기다. */
private const val SHEEN_CENTER_DEGREES = 40f
private const val SHEEN_HALF_WIDTH_DEGREES = 18f

/**
 * 레코드판의 바탕: 동심원 홈, 테두리, 그리고 판이 돌아도 제자리에 있는 빛 반사. 셋 다 돌려도 모양이
 * 같아서 돌지 않는 층에 두고 한 번만 그린다 — 도는 것은 위에 얹는 곡 그림뿐이다.
 *
 * @param labelRatio 가운데 곡 그림의 지름(판 지름 대비). 홈은 그 바깥에만 판다.
 */
internal fun Modifier.vinylSurface(labelRatio: Float): Modifier = drawWithCache {
    val radius = size.minDimension / 2
    val center = Offset(size.width / 2, size.height / 2)
    val spacing = GROOVE_SPACING.toPx()
    val grooveStroke = Stroke(width = 1.dp.toPx())
    val grooveRadii = generateSequence(radius * labelRatio + spacing) { it + spacing }
        .takeWhile { it < radius - spacing }
        .toList()
    // 각도를 0~1 로 바꿔 두 줄기를 건다. sweep 은 3시 방향에서 시계 방향으로 돈다.
    fun stop(degrees: Float) = ((degrees % 360f) + 360f) % 360f / 360f
    val sheenStops = listOf(SHEEN_CENTER_DEGREES, SHEEN_CENTER_DEGREES + 180f).flatMap { c ->
        listOf(
            stop(c - SHEEN_HALF_WIDTH_DEGREES) to Color.Transparent,
            stop(c) to vinylSheen,
            stop(c + SHEEN_HALF_WIDTH_DEGREES) to Color.Transparent,
        )
    }.sortedBy { it.first }
    val sheen = Brush.sweepGradient(
        colorStops = (listOf(0f to Color.Transparent) + sheenStops + listOf(1f to Color.Transparent)).toTypedArray(),
        center = center,
    )
    val rimStroke = Stroke(width = 1.5.dp.toPx())

    onDrawBehind {
        drawCircle(vinylDisc, radius, center)
        grooveRadii.forEachIndexed { i, r ->
            drawCircle(if (i % 2 == 0) vinylGroove else vinylGrooveFaint, r, center, style = grooveStroke)
        }
        drawCircle(sheen, radius, center)
        drawCircle(vinylRim, radius - rimStroke.width / 2, center, style = rimStroke)
    }
}
