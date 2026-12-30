package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.text.label

/** 권하는 것에서 고를지 직접 고를지. */
@Composable
internal fun ChoosingWayRow(ways: List<ChoosingWay>, selected: ChoosingWay, onSelect: (ChoosingWay) -> Unit) {
    OptionRow(title = "방법") {
        OptionChips(
            options = ways,
            selected = selected,
            labelOf = { if (it == ChoosingWay.CHORD && ChoosingWay.PHRASE !in ways) "추천" else it.label },
            onSelect = onSelect,
        )
    }
}

@Preview
@Composable
private fun ChoosingWayRowPreview() {
    JellyTubeTheme {
        Column {
            ChoosingWayRow(ways = ChoosingWay.entries, selected = ChoosingWay.PHRASE, onSelect = {})
            ChoosingWayRow(ways = ChoosingWay.entries - ChoosingWay.PHRASE, selected = ChoosingWay.DIRECT, onSelect = {})
        }
    }
}
