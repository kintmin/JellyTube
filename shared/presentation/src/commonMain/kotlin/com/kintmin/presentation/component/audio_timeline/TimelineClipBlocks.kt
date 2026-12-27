package com.kintmin.presentation.component.audio_timeline

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.color.JellyTubeColors
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.presentation.gesture.timeline.TimelineViewportState

/** 조각 블록. 맞닿은 조각도 틈이 보이도록 양옆을 띄우고, 병합한 묶음은 하나로 그린다. */
internal fun DrawScope.drawClipBlocks(
    colors: JellyTubeColors,
    viewport: TimelineViewportState,
    timeline: AudioEditTimeline,
    selectedClipIndex: Int?,
    containerColor: Color = accentContainer,
) {
    val clipInset = 1.5.dp.toPx()
    val clipCorner = CornerRadius(4.dp.toPx())
    timeline.groupRanges.forEach { group ->
        val left = viewport.xOf(timeline.clips[group.first].positionMs) + clipInset
        val right = viewport.xOf(timeline.clips[group.last].positionEndMs) - clipInset
        if (right < 0f || left > size.width) return@forEach

        val isSelected = selectedClipIndex in group
        val clipSize = Size(width = (right - left).coerceAtLeast(1f), height = size.height)
        drawRoundRect(
            color = if (isSelected) colors.accentDeep else containerColor,
            topLeft = Offset(x = left, y = 0f),
            size = clipSize,
            cornerRadius = clipCorner,
        )
        drawRoundRect(
            color = if (isSelected) colors.accentLight else colors.accentContent.copy(alpha = UNSELECTED_CLIP_BORDER_ALPHA),
            topLeft = Offset(x = left, y = 0f),
            size = clipSize,
            cornerRadius = clipCorner,
            style = Stroke(width = if (isSelected) 2.dp.toPx() else 1.dp.toPx()),
        )
    }
}
