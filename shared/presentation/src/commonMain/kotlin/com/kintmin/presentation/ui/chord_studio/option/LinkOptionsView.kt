package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.symbol
import com.kintmin.presentation.ui.chord_studio.text.text

@Composable
internal fun LinkOptionsView(
    progression: ChordProgression,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        data.flow?.let { flow ->
            DescribedOptionRow(
                title = "흐름",
                options = flow.theme.flows,
                selected = flow,
                labelOf = { it.text.name },
                description = flow.text.description,
                onSelect = { sendIntent(ChordStudioIntent.OnSelectFlow(it)) },
            )
        }
        FeelingRow(
            theme = data.theme,
            progression = progression,
            selected = data.feeling,
            countOf = { data.chordCount(feeling = it) },
            onSelect = { sendIntent(ChordStudioIntent.OnSelectFeeling(it)) },
        )
        StyleRows(
            selected = data.style,
            countOf = { data.chordCount(style = it) },
            onSelect = { sendIntent(ChordStudioIntent.OnSelectStyle(it)) },
        )
        // 만들던 곡의 앞 화음에 이은 것은 통째로 옮기면 거기서 이어지지 않는다.
        if (progression.preceding.isEmpty()) {
            PreselectedOptionRow(
                title = "시작음",
                options = PitchName.COMMON,
                selected = PitchName.COMMON.first { it.pitchClass == progression.chords.first().root.pitchClass },
                // 같은 건반도 화음에 따라 A♭ 이나 G♯ 으로 부르므로, 옮긴 첫 화음의 이름을 따라야 둘이 어긋나지 않는다.
                labelOf = { progression.take(1).startingOn(it).chords.first().root.symbol },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectStart(it)) },
            )
        }
    }
}

@Preview
@Composable
private fun LinkOptionsViewPreview() {
    val progression = ChordProgression(ChordKind.MINOR)
    JellyTubeTheme {
        LinkOptionsView(progression = progression, data = ChordStudioUiState(progression = progression), sendIntent = {})
    }
}

@Preview
@Composable
private fun LinkOptionsViewThemePreview() {
    val theme = SongTheme.RAINY_WINDOW
    val progression = ChordStudioUiState().songOf(theme).progression
    JellyTubeTheme {
        LinkOptionsView(
            progression = progression,
            data = ChordStudioUiState(theme = theme, progression = progression),
            sendIntent = {},
        )
    }
}
