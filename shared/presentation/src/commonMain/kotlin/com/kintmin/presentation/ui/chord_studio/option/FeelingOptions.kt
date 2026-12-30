package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.ui.chord_studio.text.label

@Composable
internal fun FeelingOptions(
    selected: ChordFeeling?,
    onSelect: (ChordFeeling?) -> Unit,
    countOf: (ChordFeeling) -> Int? = { null },
) {
    OptionSection(title = "느낌") {
        OptionChips(
            options = listOf(null) + ChordFeeling.entries,
            selected = selected,
            labelOf = { it.label },
            countOf = { feeling -> feeling?.let(countOf) },
            onSelect = onSelect,
        )
    }
}

@Preview
@Composable
private fun FeelingOptionsPreview() {
    JellyTubeTheme { Column { FeelingOptions(selected = ChordFeeling.DREAMY, onSelect = {}, countOf = { 12 }) } }
}
