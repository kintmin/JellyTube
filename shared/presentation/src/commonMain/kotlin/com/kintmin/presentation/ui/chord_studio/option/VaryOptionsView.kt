package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.editedMark
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.title

@Composable
internal fun VaryOptionsView(
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        OptionDescription(modifier = Modifier.padding(top = 8.dp), text = "목록에서 누르면 바로 바꿔 들려주고, 다시 누르면 뺍니다.")
        data.placement?.editedMark?.let { OptionDescription(it) }
        StyleRows(
            selected = data.style,
            countOf = { data.techniqueCount(style = it) },
            onSelect = { sendIntent(ChordStudioIntent.OnSelectStyle(it)) },
            countNoun = "변주",
        )
        OptionRow(title = "종류") {
            OptionChips(
                options = listOf(null) + ChordTechniqueGroup.entries,
                selected = data.techniqueGroup,
                labelOf = { it?.title ?: "모든 종류" },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectTechniqueGroup(it)) },
                countOf = { group -> group?.let { data.techniqueCount(group = it) } },
                countNoun = "변주",
            )
        }
        // 만들던 곡에서는 그 곡의 빠르기로 친다.
        if (data.placement == null) {
            PreselectedOptionRow(
                title = "빠르기",
                options = ChordTempo.entries,
                selected = data.variation.tempo,
                labelOf = { it.label },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectTempo(it)) },
            )
        }
        PreselectedOptionRow(
            title = "세기",
            options = ChordDynamics.entries,
            selected = data.variation.dynamics,
            labelOf = { it.label },
            onSelect = { sendIntent(ChordStudioIntent.OnSelectDynamics(it)) },
        )
    }
}

@Preview
@Composable
private fun VaryOptionsViewPreview() {
    JellyTubeTheme {
        VaryOptionsView(data = ChordStudioUiState(progression = ChordProgression(ChordKind.MAJOR)), sendIntent = {})
    }
}
