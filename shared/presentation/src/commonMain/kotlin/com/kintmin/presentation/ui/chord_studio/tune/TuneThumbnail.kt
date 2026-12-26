package com.kintmin.presentation.ui.chord_studio.tune

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.component.drawLayerNotes

/** 멜로디가 오르내리는 모양을 줄여 그린다. */
@Composable
internal fun TuneThumbnail(sung: SungTune, modifier: Modifier = Modifier) {
    val layer = remember(sung) { MelodyNoteLayer(MelodyInstrument.LEAD, sung.notes) }
    val endTick = sung.skeleton.last().endTick
    val color = JellyTubeTheme.colors.accentMid
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(JellyTubeTheme.colors.subtleFill, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp),
    ) {
        drawLayerNotes(layer = layer, color = color, xOf = { it * size.width / endTick })
    }
}

@Preview
@Composable
private fun TuneThumbnailPreview() {
    val chords = ChordGenre.POP.example
    val tune = recommendTunes(chords, placement = null, feeling = null, count = 1).first()
    JellyTubeTheme { TuneThumbnail(sung = checkNotNull(singTune(chords.copy(tune = tune), placement = null))) }
}
