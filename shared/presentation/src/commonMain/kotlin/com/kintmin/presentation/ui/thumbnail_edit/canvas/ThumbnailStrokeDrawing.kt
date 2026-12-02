package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke

/**
 * 획 하나를 그린다. 지우개는 [BlendMode.Clear] 라 **오프스크린 레이어 안에서만** 제 일을 한다 —
 * 레이어 밖에서 부르면 아래 그림까지 구멍이 난다.
 */
internal fun DrawScope.drawThumbnailStroke(stroke: ThumbnailStroke) {
    when (stroke) {
        is ThumbnailStroke.Pen -> drawStrokeShape(
            stroke = stroke,
            color = Color(stroke.colorArgb),
            alpha = stroke.opacity,
            blendMode = BlendMode.SrcOver,
        )

        is ThumbnailStroke.Erase -> drawStrokeShape(
            stroke = stroke,
            color = Color.Transparent,
            alpha = 1f,
            blendMode = BlendMode.Clear,
        )
    }
}

private fun DrawScope.drawStrokeShape(
    stroke: ThumbnailStroke,
    color: Color,
    alpha: Float,
    blendMode: BlendMode,
) {
    val points = stroke.points
    if (points.isEmpty()) return

    // 점 하나는 찍은 것이다. 선으로 그리면 아무것도 남지 않는다.
    if (points.size == 1) {
        drawCircle(
            color = color,
            radius = stroke.widthPx / 2f,
            center = points.first().toOffset(),
            alpha = alpha,
            blendMode = blendMode,
        )
        return
    }

    drawPath(
        path = points.toPath(),
        color = color,
        alpha = alpha,
        style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = blendMode,
    )
}

internal fun ThumbnailPoint.toOffset() = Offset(x = x.toFloat(), y = y.toFloat())

internal fun List<ThumbnailPoint>.toPath(): Path = Path().apply {
    val first = first()
    moveTo(first.x.toFloat(), first.y.toFloat())
    for (index in 1 until size) {
        val point = this@toPath[index]
        lineTo(point.x.toFloat(), point.y.toFloat())
    }
}
