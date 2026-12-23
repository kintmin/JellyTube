package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeChipDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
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
        SectionHeader(text = "느낌")
        FlowRow(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OptionChips(
                options = listOf(null) + ChordFeeling.entries,
                selected = data.feeling,
                labelOf = { it.label },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectFeeling(it)) },
            )
        }
        OptionRow(title = "시대") {
            OptionChips(
                options = listOf(null) + ChordEra.entries,
                selected = data.era,
                labelOf = { it.label },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectEra(it)) },
            )
        }
        OptionRow(title = "리듬") {
            OptionChips(
                options = ChordPattern.entries,
                selected = data.pattern,
                labelOf = { it.label },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectPattern(it)) },
            )
        }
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

@Composable
private fun OptionRow(title: String, chips: @Composable () -> Unit) {
    Row(
        modifier = Modifier.padding(start = screenHorizontalMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = JellyTubeTheme.colors.contentMuted,
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(start = 12.dp, end = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips()
        }
    }
}

@Composable
private fun <T> OptionChips(options: List<T>, selected: T, labelOf: (T) -> String, onSelect: (T) -> Unit) {
    options.forEach { option ->
        FilterChip(
            selected = option == selected,
            onClick = { onSelect(option) },
            label = { Text(labelOf(option)) },
            colors = JellyTubeChipDefaults.filterChipColors(),
            // 고른 칩의 채움은 배경과 밝기가 비슷해 테두리로 드러낸다.
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = option == selected,
                selectedBorderColor = MaterialTheme.colorScheme.tertiary,
                selectedBorderWidth = 1.dp,
            ),
        )
    }
}

@Preview
@Composable
private fun ChordOptionsViewPreview() {
    JellyTubeTheme {
        ChordOptionsView(data = ChordStudioUiState(), sendIntent = {})
    }
}

@Preview
@Composable
private fun OptionRowPreview() {
    JellyTubeTheme {
        OptionRow(title = "리듬") {
            OptionChips(
                options = ChordPattern.entries,
                selected = ChordPattern.WALTZ,
                labelOf = { it.label },
                onSelect = {},
            )
        }
    }
}
