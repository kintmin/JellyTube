package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.component.core.OptionChips

@Composable
internal fun TonalityChipsView(selected: Tonality, onSelect: (Tonality) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        OptionChips(options = Tonality.entries, selected = selected, labelOf = { it.label }, onSelect = onSelect)
    }
}

/** 줄 사이는 칩의 터치 영역이 이미 벌린다. 더 벌리면 낮은 화면에서 안내 글이 가려진다. */
@Composable
internal fun TonalityAndLevelChipsView(
    tonality: Tonality,
    level: EarTestLevel,
    onSelectTonality: (Tonality) -> Unit,
    onSelectLevel: (EarTestLevel) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TonalityChipsView(selected = tonality, onSelect = onSelectTonality)
        LevelChipsView(selected = level, onSelect = onSelectLevel)
    }
}

@Preview
@Composable
private fun TonalityChipsViewPreview() {
    JellyTubeTheme {
        TonalityAndLevelChipsView(
            tonality = Tonality.MAJOR,
            level = EarTestLevel.BEGINNER,
            onSelectTonality = {},
            onSelectLevel = {},
        )
    }
}
