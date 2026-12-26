package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.text.label

private enum class StyleAxis(val label: String, val styles: List<ChordStyle>) {
    ERA("시대", ChordEra.entries),
    GENRE("장르", ChordGenre.entries),
}

/** 시대와 장르는 한 번에 하나만 고르므로, 연 쪽의 것만 보인다. 둘 다 늘어놓으면 하나를 고를 때 다른 쪽이 까닭 없이 풀려 보인다. */
@Composable
internal fun StyleRows(
    selected: ChordStyle?,
    countOf: (ChordStyle) -> Int,
    onSelect: (ChordStyle?) -> Unit,
    countNoun: String = "화음",
) {
    var openedAxis by rememberSaveable { mutableStateOf<StyleAxis?>(null) }
    val axis = when (selected) {
        is ChordEra -> StyleAxis.ERA
        is ChordGenre -> StyleAxis.GENRE
        null -> openedAxis
    }
    OptionRow(title = "스타일") {
        OptionChips(
            options = listOf(null) + StyleAxis.entries,
            selected = axis,
            labelOf = { it?.label ?: "전체" },
            onSelect = {
                openedAxis = it
                if (it != axis && selected != null) onSelect(null)
            },
        )
    }
    if (axis != null) {
        OptionRow(title = axis.label) {
            OptionChips<ChordStyle?>(
                options = axis.styles,
                selected = selected,
                labelOf = { it?.label.orEmpty() },
                countOf = { it?.let(countOf) },
                countNoun = countNoun,
                onSelect = onSelect,
            )
        }
    }
}

@Preview
@Composable
private fun StyleRowsPreview() {
    JellyTubeTheme {
        Column {
            StyleRows(selected = null, countOf = { 12 }, onSelect = {})
            StyleRows(selected = ChordGenre.JAZZ, countOf = { 12 }, onSelect = {})
        }
    }
}
