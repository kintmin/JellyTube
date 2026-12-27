package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.ui.ear_training.label

@Composable
internal fun LevelChipsView(selected: EarTestLevel, onSelect: (EarTestLevel) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        OptionChips(options = EarTestLevel.entries, selected = selected, labelOf = { it.label }, onSelect = onSelect)
    }
}

@Preview
@Composable
private fun LevelChipsViewPreview() {
    JellyTubeTheme { LevelChipsView(selected = EarTestLevel.BEGINNER, onSelect = {}) }
}
