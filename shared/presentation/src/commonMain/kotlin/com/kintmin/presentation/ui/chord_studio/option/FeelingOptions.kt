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
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.ui.chord_studio.text.label

/** 맨 먼저 고르는 것이라 모두 보이게 둔다. */
@Composable
internal fun FeelingOptions(
    selected: ChordFeeling?,
    onSelect: (ChordFeeling?) -> Unit,
    countOf: (ChordFeeling) -> Int? = { null },
) {
    SectionHeader(text = "느낌")
    FlowRow(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
