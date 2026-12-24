package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeChipDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.presentation.ui.chord_studio.text.text

@Composable
internal fun OptionRow(title: String, chips: @Composable () -> Unit) {
    TitledRow(title = title) {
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
internal fun TitledRow(title: String, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.padding(start = screenHorizontalMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = JellyTubeTheme.colors.contentMuted,
        )
        content()
    }
}

@Composable
internal fun <T> OptionChips(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    countOf: (T) -> Int? = { null },
    countNoun: String = "화음",
) {
    options.forEach { option ->
        OptionChip(
            label = labelOf(option),
            isSelected = option == selected,
            onClick = { onSelect(option) },
            count = countOf(option),
            countNoun = countNoun,
        )
    }
}

@Composable
internal fun OptionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    count: Int? = null,
    countNoun: String = "화음",
) {
    FilterChip(
        modifier = if (count == null) Modifier else Modifier.semantics { contentDescription = "$label, $countNoun ${count}개" },
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(label)
            if (count != null) {
                Text(
                    modifier = Modifier.padding(start = 4.dp),
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        colors = JellyTubeChipDefaults.filterChipColors(),
        // 고른 칩의 채움은 배경과 밝기가 비슷해 테두리로 드러낸다.
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            selectedBorderColor = MaterialTheme.colorScheme.tertiary,
            selectedBorderWidth = 1.dp,
        ),
    )
}

@Preview
@Composable
private fun OptionRowPreview() {
    JellyTubeTheme {
        OptionRow(title = "리듬") {
            OptionChips(
                options = ChordPattern.FAITHFUL,
                selected = ChordPattern.WALTZ,
                labelOf = { it.text.name },
                onSelect = {},
            )
        }
    }
}
