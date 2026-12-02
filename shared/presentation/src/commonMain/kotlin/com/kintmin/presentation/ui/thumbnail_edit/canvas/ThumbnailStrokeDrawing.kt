package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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

    // 한 칸짜리 선은 안티앨리어싱을 끈다. 켜면 1px 이 네 칸에 흐리게 퍼져 도트가 뭉갠다.
    val isHairline = stroke.widthPx <= 1f

    // 점 하나는 찍은 것이다. 선으로 그리면 아무것도 남지 않는다.
    if (points.size == 1) {
        val center = points.first().toOffset()
        if (isHairline) {
            drawRect(
                color = color,
                topLeft = center,
                size = Size(width = 1f, height = 1f),
                alpha = alpha,
                blendMode = blendMode,
            )
        } else {
            drawCircle(
                color = color,
                radius = stroke.widthPx / 2f,
                center = center,
                alpha = alpha,
                blendMode = blendMode,
            )
        }
        return
    }

    if (isHairline) {
        drawIntoCanvas { canvas ->
            canvas.drawPath(
                points.toPath(),
                Paint().also { paint ->
                    paint.isAntiAlias = false
                    paint.style = PaintingStyle.Stroke
                    paint.strokeWidth = stroke.widthPx
                    paint.strokeCap = StrokeCap.Square
                    paint.color = color
                    paint.alpha = alpha
                    paint.blendMode = blendMode
                },
            )
        }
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

/** 지워질 자리와 지금 손가락이 있는 자리. 누르고 있는 동안 어디가 지워지는지 보여 준다. */
internal fun DrawScope.drawErasePreview(
    points: List<ThumbnailPoint>,
    widthPx: Float,
    color: Color,
    outlineWidthPx: Float,
) {
    if (points.isEmpty()) return

    if (points.size > 1) {
        drawPath(
            path = points.toPath(),
            color = color,
            alpha = 0.3f,
            style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    val cursor = points.last().toOffset()
    if (widthPx <= 1f) {
        // 한 칸을 지울 때는 그 칸만 또렷하게 보여 준다.
        drawRect(
            color = color,
            topLeft = cursor,
            size = Size(width = 1f, height = 1f),
            style = Stroke(width = outlineWidthPx),
        )
    } else {
        drawCircle(
            color = color,
            radius = widthPx / 2f,
            center = cursor,
            style = Stroke(width = outlineWidthPx),
        )
    }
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
