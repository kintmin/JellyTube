package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.text.label

/** 처음 고른 느낌이 따라온 것이 보이도록 테마나 첫 화음의 느낌을 앞에 둔다. */
@Composable
internal fun FeelingRow(
    theme: SongTheme?,
    progression: ChordProgression,
    selected: ChordFeeling?,
    onSelect: (ChordFeeling?) -> Unit,
    countOf: (ChordFeeling) -> Int? = { null },
) {
    val leading = theme?.feelings ?: progression.allChords.first().kind.impression.feelings
    // 앞에 둔 느낌이 바뀌면 옆으로 민 줄도 되돌린다.
    key(leading) {
        OptionRow(title = "느낌") {
            OptionChips(
                options = listOf(null) + (leading + ChordFeeling.entries).distinct(),
                selected = selected,
                labelOf = { it.label },
                countOf = { feeling -> feeling?.let(countOf) },
                onSelect = onSelect,
            )
        }
    }
}

@Preview
@Composable
private fun FeelingRowPreview() {
    JellyTubeTheme {
        FeelingRow(theme = null, progression = ChordProgression(ChordKind.DREAM), selected = ChordFeeling.DREAMY, onSelect = {})
    }
}
