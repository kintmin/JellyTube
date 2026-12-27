package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.screenHorizontalMargin

/** 틀 없이 놓은 바다가 글과 만나는 쪽. */
internal enum class SeaEdge { BOTTOM, START, END }

/** [edge] 쪽을 [color] 로 잦아들게 해 옆의 글과 잇는다. */
internal fun Modifier.fadeInto(color: Color, edge: SeaEdge): Modifier = drawWithContent {
    drawContent()
    drawRect(
        when (edge) {
            SeaEdge.BOTTOM -> Brush.verticalGradient(listOf(Color.Transparent, color), startY = size.height * .62f)
            SeaEdge.START -> Brush.horizontalGradient(listOf(color, Color.Transparent), endX = screenHorizontalMargin.toPx())
            SeaEdge.END -> Brush.horizontalGradient(listOf(Color.Transparent, color), startX = size.width - 72.dp.toPx())
        },
    )
}

/** 맨 위에 얹은 높이 [height] 의 제목이나 손잡이가 밝은 물빛에서도 보이게 [scrim] 을 드리운다. */
internal fun Modifier.shadeTop(scrim: Color, height: Dp): Modifier = drawWithContent {
    drawContent()
    drawRect(Brush.verticalGradient(listOf(scrim, Color.Transparent), endY = height.toPx() * 2.4f))
}
