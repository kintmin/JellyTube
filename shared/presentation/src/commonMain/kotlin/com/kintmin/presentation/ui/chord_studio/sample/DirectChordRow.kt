package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.suits
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.option.DirectChordOptions
import com.kintmin.presentation.ui.chord_studio.text.label

/** 이은 화음을 골랐으면 누르는 대로 그것을 바꾸고, 아니면 [DirectChordRow] 에서 듣고 잇는다. */
internal fun LazyListScope.directChordItem(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    item(key = "direct") {
        DirectChordOptions(
            chord = data.selectedLink?.let { data.progression?.chords?.get(it) } ?: data.directChord,
            onSelect = { sendIntent(ChordStudioIntent.OnSelectDirectChord(it)) },
        )
    }
}

/** 직접 고른 화음을 듣고 시작하거나 잇는 줄. */
@Composable
internal fun DirectChordRow(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    val chord = data.directChord
    val next = data.directNext
    ChordSampleRow(
        name = chord.label,
        term = chord.kind.text.name,
        detail = chord.notes.joinToString { it.label },
        isSounding = data.sounding?.let { it.sample == data.directSample } == true,
        onClick = {
            sendIntent(if (next == null) ChordStudioIntent.OnClickSample(ChordSample.Single(chord)) else ChordStudioIntent.OnClickNext(next))
        },
        actionText = if (next == null) "시작" else "잇기",
        onClickAction = {
            sendIntent(if (next == null) ChordStudioIntent.OnStartLinking(ChordProgression(chord)) else ChordStudioIntent.OnClickLink(next))
        },
        mark = "멜로디에 어울림".takeIf { data.melody?.let(chord::suits) == true },
    )
}

@Preview
@Composable
private fun DirectChordRowPreview() {
    JellyTubeTheme { DirectChordRow(data = ChordStudioUiState(), sendIntent = {}) }
}
