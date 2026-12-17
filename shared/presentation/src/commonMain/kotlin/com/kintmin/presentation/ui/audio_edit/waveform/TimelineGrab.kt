package com.kintmin.presentation.ui.audio_edit.waveform

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.presentation.designsystem.theme.color.JellyTubeColors
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.ui.audio_edit.GRABBED_CLIP_HIGHLIGHT_ALPHA

/**
 * 파형에서 꾹 눌러 잡은 대상. 손가락을 떼면 null이 된다.
 *
 * [edge]가 null이면 조각(병합했으면 그 묶음)을 통째로 옮기는 중이고, 아니면 그 경계로 길이를 조절하는 중이다.
 */
data class TimelineGrab(
    val clipIndex: Int,
    val edge: AudioEditTimeline.Edge?,
)

/**
 * 잡은 대상 강조. 두 모드를 색이 아니라 강조되는 모양으로 구분한다.
 *
 * - 이동: 잡은 조각이 들려 올라간 것처럼 밝아지고 테두리가 굵어지며, 다른 조각은 흐려진다
 * - 길이 조절: 잡은 경계에 위아래를 관통하는 세로선을 긋는다(손잡이 강조는 [drawClipGrips])
 */
internal fun DrawScope.drawGrabHighlight(
    colors: JellyTubeColors,
    viewport: TimelineViewportState,
    timeline: AudioEditTimeline,
    grab: TimelineGrab?,
) {
    val grabbedClip = grab?.let { timeline.clips.getOrNull(it.clipIndex) } ?: return
    val clipInset = 1.5.dp.toPx()
    val clipCorner = CornerRadius(4.dp.toPx())

    when (grab.edge) {
        null -> {
            // 병합한 묶음은 같이 움직이므로 묶음 전체를 강조한다
            val grabbedGroup = timeline.groupRangeOf(grab.clipIndex)
            timeline.groupRanges.forEach { group ->
                val left = viewport.xOf(timeline.clips[group.first].positionMs) + clipInset
                val right = viewport.xOf(timeline.clips[group.last].positionEndMs) - clipInset
                if (right < 0f || left > size.width) return@forEach
                val clipSize = Size(width = (right - left).coerceAtLeast(1f), height = size.height)

                if (group == grabbedGroup) {
                    drawRoundRect(
                        color = colors.overlayContent.copy(alpha = GRABBED_CLIP_HIGHLIGHT_ALPHA),
                        topLeft = Offset(x = left, y = 0f),
                        size = clipSize,
                        cornerRadius = clipCorner,
                    )
                    drawRoundRect(
                        color = colors.accentLight,
                        topLeft = Offset(x = left, y = 0f),
                        size = clipSize,
                        cornerRadius = clipCorner,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                } else {
                    drawRoundRect(
                        color = colors.overlayScrim,
                        topLeft = Offset(x = left, y = 0f),
                        size = clipSize,
                        cornerRadius = clipCorner,
                    )
                }
            }
        }

        else -> {
            val edgeMs = when (grab.edge) {
                AudioEditTimeline.Edge.Start -> grabbedClip.positionMs
                AudioEditTimeline.Edge.End -> grabbedClip.positionEndMs
            }
            drawRect(
                color = colors.overlayContent,
                topLeft = Offset(x = viewport.xOf(edgeMs) - 1.dp.toPx(), y = 0f),
                size = Size(width = 2.dp.toPx(), height = size.height),
            )
        }
    }
}
