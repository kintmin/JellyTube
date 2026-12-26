package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.textIn

/** 맨 먼저 고르는 모양은 모두 보이게 둔다. */
@Composable
internal fun ArrangeOptionsView(
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(text = "모양")
        FlowRow(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OptionChips(
                options = SongForm.entries,
                selected = data.songForm,
                labelOf = { it.text.name },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectSongForm(it)) },
            )
        }
        OptionDescription(data.songForm.text.description)
        val contrast = data.arranged?.parts.orEmpty().find { it.kind == SongPartKind.CONTRAST }
        if (contrast != null) {
            DescribedOptionRow(
                title = contrast.textIn(data.songForm).name,
                options = data.contrasts.map { it.flow },
                selected = data.contrast?.flow,
                labelOf = { it.text.name },
                description = data.contrast?.flow?.text?.description.orEmpty(),
                onSelect = { sendIntent(ChordStudioIntent.OnSelectContrast(it)) },
            )
        }
    }
}

@Preview
@Composable
private fun ArrangeOptionsViewPreview() {
    val theme = SongTheme.RAINY_WINDOW
    val song = ChordStudioUiState().songOf(theme)
    JellyTubeTheme {
        ArrangeOptionsView(
            data = ChordStudioUiState(
                stage = Stage.ARRANGING,
                theme = theme,
                progression = song.progression,
                chosenVariation = song.variation,
                tune = song.tune,
            ),
            sendIntent = {},
        )
    }
}
