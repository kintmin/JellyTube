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

/**
 * 지우개가 지금 닿아 있는 자리와 그 크기. **지나온 자취는 그리지 않는다** — 지워진 구멍이
 * 그 자리에 이미 보인다.
 *
 * 밝은 선을 어두운 선으로 감싸 두 겹으로 그린다. 뒤에 오는 것이 아무 사진이라 한 가지 색으로는
 * 통째로 사라지는 배경이 생긴다.
 */
internal fun DrawScope.drawErasePreview(
    points: List<ThumbnailPoint>,
    widthPx: Float,
    coreColor: Color,
    edgeColor: Color,
    outlineWidthPx: Float,
) {
    val cursor = points.lastOrNull()?.toOffset() ?: return

    // 한 칸을 지울 때는 원이 아니라 그 칸을 보여 준다 — 지워지는 모양이 사각형이다.
    if (widthPx <= 1f) {
        drawOutlinedRect(cursor = cursor, color = edgeColor, outlineWidthPx = outlineWidthPx * 2f)
        drawOutlinedRect(cursor = cursor, color = coreColor, outlineWidthPx = outlineWidthPx)
        return
    }

    drawCircle(
        color = edgeColor,
        radius = widthPx / 2f,
        center = cursor,
        style = Stroke(width = outlineWidthPx * 2f),
    )
    drawCircle(
        color = coreColor,
        radius = widthPx / 2f,
        center = cursor,
        style = Stroke(width = outlineWidthPx),
    )
}

private fun DrawScope.drawOutlinedRect(cursor: Offset, color: Color, outlineWidthPx: Float) {
    drawRect(
        color = color,
        topLeft = cursor,
        size = Size(width = 1f, height = 1f),
        style = Stroke(width = outlineWidthPx),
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
