package com.kintmin.presentation.component

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer

/** 이보다 좁은 음역은 이만큼으로 보고 그린다. 한 음만 찍은 레이어가 칸을 꽉 채우지 않게 한다. */
private const val MIN_SEMITONES = 12

/** 레이어의 음표 배치를 [top] 부터 [height] 안에 줄여 그린다. [xOf] 는 틱의 가로 자리다. */
internal fun DrawScope.drawLayerNotes(
    layer: MelodyNoteLayer,
    color: Color,
    xOf: (tick: Int) -> Float,
    top: Float = 0f,
    height: Float = size.height,
) {
    val lowest = layer.notes.minOfOrNull { it.midi } ?: return
    val semitones = maxOf(layer.notes.maxOf { it.midi } - lowest, MIN_SEMITONES)
    val padding = height * 0.15f
    val barHeight = maxOf((height - padding * 2) / (semitones + 1), 2.dp.toPx())
    for (note in layer.notes) {
        val left = xOf(note.startTick)
        val right = xOf(note.endTick)
        if (right < 0 || left > size.width) continue
        val y = top + height - padding - barHeight - (note.midi - lowest) * (height - padding * 2 - barHeight) / semitones
        drawRoundRect(color, Offset(left, y), Size((right - left).coerceAtLeast(2f), barHeight), CornerRadius(barHeight / 2))
    }
}

/** 음원 레이어에서 소리가 놓인 자리를 덩이로 그린다. [xOf] 는 시각(ms)의 가로 자리다. */
internal fun DrawScope.drawLayerClips(
    layer: MelodyAudioLayer,
    color: Color,
    xOf: (ms: Long) -> Float,
    top: Float = 0f,
    height: Float = size.height,
) {
    val padding = height * 0.15f
    val timeline = layer.timeline
    for (group in timeline.groupRanges) {
        val left = xOf(timeline.clips[group.first].positionMs)
        val right = xOf(minOf(timeline.clips[group.last].positionEndMs, timeline.endMs))
        if (right <= left || right < 0 || left > size.width) continue
        drawRoundRect(color, Offset(left, top + padding), Size(right - left, height - padding * 2), CornerRadius(4.dp.toPx()))
    }
}
