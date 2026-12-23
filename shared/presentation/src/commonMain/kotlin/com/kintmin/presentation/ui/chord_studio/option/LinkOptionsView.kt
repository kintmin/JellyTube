package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.symbol

@Composable
internal fun LinkOptionsView(
    progression: ChordProgression,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        OptionRow(title = "시작음") {
            OptionChips(
                options = PitchName.COMMON,
                selected = progression.start,
                // 같은 건반도 화음에 따라 A♭ 이나 G♯ 으로 부르므로, 옮긴 첫 화음의 이름을 따라야 둘이 어긋나지 않는다.
                labelOf = { progression.take(1).copy(start = it).chords.first().root.symbol },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectStart(it)) },
            )
        }
        StyleRows(
            selected = data.style,
            countOf = data::nextChordCount,
            onSelect = { sendIntent(ChordStudioIntent.OnSelectStyle(it)) },
        )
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
