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
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.LinkingUnit
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import com.kintmin.presentation.ui.chord_studio.text.label

private val MELODIC_INSTRUMENTS = MelodyInstrument.entries.filterNot { it.isDrums }

/** 처음 고르는 느낌은 모두 보이게 두고, 나머지는 한 줄씩 옆으로 민다. */
@Composable
internal fun ChordOptionsView(
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // 새로 만들 때는 들어오기 전에 이미 고른다.
        if (data.placement != null) {
            OptionRow(title = "시작") {
                OptionChips(
                    options = StartingPoint.entries,
                    selected = data.startingPoint,
                    labelOf = { it.label },
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectStartingPoint(it)) },
                )
            }
        }
        if (data.startingPoint == StartingPoint.CHORD) {
            val isLinkingOneByOne = data.linkingUnit == LinkingUnit.CHORD
            if (data.canLinkPhrases) {
                LinkingUnitRow(selected = data.linkingUnit, onSelect = { sendIntent(ChordStudioIntent.OnSelectLinkingUnit(it)) })
            }
            SectionHeader(text = "느낌")
            FlowRow(
                modifier = Modifier.padding(horizontal = screenHorizontalMargin),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OptionChips(
                    options = listOf(null) + ChordFeeling.entries,
                    selected = data.feeling,
                    labelOf = { it.label },
                    countOf = { feeling -> if (feeling != null && isLinkingOneByOne) data.chordCount(feeling = feeling) else null },
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectFeeling(it)) },
                )
            }
            if (isLinkingOneByOne) {
                StyleRows(
                    selected = data.style,
                    countOf = { data.chordCount(style = it) },
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectStyle(it)) },
                )
            }
            if (data.canChooseStart) {
                PreselectedOptionRow(
                    title = "시작음",
                    options = PitchName.COMMON,
                    selected = data.start,
                    labelOf = { it.symbol },
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectStart(it)) },
                )
            }
        }
        // 있던 레이어에 이어 붙이면 그 레이어의 소리로 울린다.
        if (data.placement?.instrument == null) {
            OptionRow(title = "소리") {
                OptionChips(
                    options = MELODIC_INSTRUMENTS,
                    selected = data.instrument,
                    labelOf = { it.label },
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectInstrument(it)) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun ChordOptionsViewPreview() {
    JellyTubeTheme {
        ChordOptionsView(data = ChordStudioUiState(startingPoint = StartingPoint.CHORD), sendIntent = {})
    }
}
