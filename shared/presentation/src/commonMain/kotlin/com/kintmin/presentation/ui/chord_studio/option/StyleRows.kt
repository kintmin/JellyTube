package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.presentation.ui.chord_studio.text.label

/** 시대와 장르 가운데 하나를 고르는 두 줄. */
@Composable
internal fun StyleRows(
    selected: ChordStyle?,
    countOf: (ChordStyle) -> Int,
    onSelect: (ChordStyle?) -> Unit,
) {
    StyleRow(title = "시대", allLabel = "모든 시대", styles = ChordEra.entries, selected = selected, countOf = countOf, onSelect = onSelect)
    StyleRow(title = "장르", allLabel = "모든 장르", styles = ChordGenre.entries, selected = selected, countOf = countOf, onSelect = onSelect)
}

@Composable
private fun StyleRow(
    title: String,
    allLabel: String,
    styles: List<ChordStyle>,
    selected: ChordStyle?,
    countOf: (ChordStyle) -> Int,
    onSelect: (ChordStyle?) -> Unit,
) {
    val selectedHere = selected.takeIf { it in styles }
    OptionRow(title = title) {
        OptionChips(
            options = listOf(null) + styles,
            selected = selectedHere,
            labelOf = { it?.label ?: allLabel },
            countOf = { it?.let(countOf) },
            // 다른 줄을 골라 두었으면 여기는 이미 '모든' 이라, 그것을 눌러도 다른 줄이 풀리면 안 된다.
            onSelect = { if (it != selectedHere) onSelect(it) },
        )
    }
}

@Preview
@Composable
private fun StyleRowsPreview() {
    JellyTubeTheme {
        Column {
            StyleRows(selected = ChordGenre.JAZZ, countOf = { 12 }, onSelect = {})
        }
    }
}
