package com.kintmin.presentation.ui.chord_studio.vary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import kotlin.random.Random

/** 이보다 길면 한 마디가 너무 좁아 치는 모양이 뭉개진다. */
private const val MAX_BARS = 4

/** 음을 벌리고 좁힌 것이 보이도록 높이의 눈금을 고정해 둔다. */
private val KEYS = 36..84

/** 반주가 음을 놓는 모양을 앞의 몇 마디만 줄여 그린다. 변주는 귀로만 달라져, 무엇이 바뀌었는지 눈으로도 보여야 한다. */
@Composable
internal fun AccompanimentThumbnail(
    varied: ChordSample.Varied,
    placement: ChordPlacement?,
    soundingLink: Int?,
    modifier: Modifier = Modifier,
) {
    // 우연에 맡기는 방식도 화면을 다시 그릴 때마다 모양이 바뀌면 안 된다.
    val played = remember(varied, placement) { performChords(varied, ChordPattern.BLOCK, MelodyInstrument.LEAD, Random(0), placement) }
    val section = played.score.chordSections.single()
    val endTick = minOf(section.lengthTick, MAX_BARS * played.score.ticksPerBar)
    val soundingTicks = soundingLink?.let { link ->
        val cues = played.cues.dropWhile { it.chordIndex != link }
        cues.firstOrNull()?.let { it.startTick until (cues.firstOrNull { cue -> cue.chordIndex != link }?.startTick ?: section.lengthTick) }
    }
    val colors = JellyTubeTheme.colors
    Canvas(
        modifier = modifier
            .height(64.dp)
            .background(colors.subtleFill, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        val thickness = 3.dp.toPx()
        fun draw(note: MelodyNote, isBass: Boolean) {
            if (note.startTick >= endTick) return
            val left = note.startTick * size.width / endTick
            val right = minOf(note.endTick, endTick) * size.width / endTick
            val y = (size.height - thickness) * (KEYS.last - note.midi.coerceIn(KEYS)) / (KEYS.last - KEYS.first)
            val color = when {
                soundingTicks != null && note.startTick in soundingTicks -> colors.accentLight
                isBass -> colors.accentContent
                else -> colors.accentMid
            }
            // 같은 음을 두드려도 하나로 붙어 보이지 않게 끝을 조금 남긴다.
            val width = (right - left - 1.dp.toPx()).coerceAtLeast(2.dp.toPx())
            drawRoundRect(color, Offset(left, y), Size(width, thickness), CornerRadius(thickness / 2))
        }
        section.parts.filter { it.role != ChordRole.TUNE }.forEach { part ->
            val layer = part.layerIndex?.let(played.score.layers::get) as? MelodyNoteLayer
            layer?.notes?.forEach { draw(it, isBass = part.role == ChordRole.BASS) }
        }
    }
}

@Preview
@Composable
private fun AccompanimentThumbnailPreview() {
    val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
    JellyTubeTheme {
        Column {
            listOf(ChordPattern.BLOCK, ChordPattern.UP_AND_DOWN, ChordPattern.WALTZ).forEach { pattern ->
                val variation = song.variation.copy(pattern = pattern, voicing = ChordVoicing.OPEN)
                AccompanimentThumbnail(varied = song.copy(variation = variation), placement = null, soundingLink = 1)
            }
        }
    }
}
