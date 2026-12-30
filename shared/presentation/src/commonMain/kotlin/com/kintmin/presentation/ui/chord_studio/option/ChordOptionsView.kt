package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import com.kintmin.presentation.ui.chord_studio.text.label

/** 베이스 기타는 화음이 아니라 그 아래의 베이스를 치는 소리라 뺀다. */
private val CHORD_INSTRUMENTS = MelodyInstrument.entries.filterNot { it.isDrums || it == MelodyInstrument.BASS_GUITAR }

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
            ChoosingWayRow(
                ways = data.choosingWays,
                selected = data.choosingWay,
                onSelect = { sendIntent(ChordStudioIntent.OnSelectChoosingWay(it)) },
            )
            if (data.choosingWay != ChoosingWay.DIRECT) {
                FeelingOptions(
                    selected = data.feeling,
                    countOf = { feeling -> if (data.choosingWay == ChoosingWay.CHORD) data.chordCount(feeling) else null },
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectFeeling(it)) },
                )
            }
            if (data.choosingWay != ChoosingWay.DIRECT && data.canChooseStart) {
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
                    options = CHORD_INSTRUMENTS,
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
