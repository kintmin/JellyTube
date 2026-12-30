package com.kintmin.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 레이어를 위에서부터 한 줄씩, 곡 전체가 폭에 들어오게 그린다. [score] 가 null 이면 바탕만 그린다. */
@Composable
internal fun ScoreThumbnail(score: MelodyScore?, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    Canvas(modifier = modifier.background(colors.subtleFill)) {
        if (score == null) return@Canvas
        val endMs = maxOf(score.endMs, score.msOf(score.ticksPerBar))
        val laneHeight = size.height / score.layers.size.coerceAtLeast(MIN_LANES)
        score.layers.forEachIndexed { index, layer ->
            val top = laneHeight * index
            when (layer) {
                is MelodyNoteLayer ->
                    drawLayerNotes(layer, colors.accentMid, { tick -> size.width * score.msOf(tick) / endMs }, top, laneHeight)

                is MelodyAudioLayer ->
                    drawLayerClips(layer, colors.accentMid, { ms -> size.width * ms / endMs }, top, laneHeight)
            }
        }
    }
}

/** 레이어가 하나뿐일 때 음표 하나가 칸 전체만큼 굵어지지 않게 한다. */
private const val MIN_LANES = 3

@Preview
@Composable
private fun ScoreThumbnailPreview() {
    JellyTubeTheme {
        ScoreThumbnail(
            score = MelodyScore(
                layers = listOf(
                    MelodyNoteLayer(MelodyInstrument.LEAD, listOf(64, 67, 69, 67).mapIndexed { i, midi -> MelodyNote(i * 480, 480, midi) }),
                    MelodyNoteLayer(MelodyInstrument.BASS, listOf(MelodyNote(0, 960, 40), MelodyNote(960, 960, 45))),
                ),
            ),
            modifier = Modifier.fillMaxWidth().height(72.dp),
        )
    }
}
