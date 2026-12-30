package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.symbolFrom
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.chord_studio.text.title

/**
 * 이름을 아는 화음을 바로 고르는 근음과 베이스, 종류. 베이스는 근음밖에 없어도 보인다. 있다 없다 하면 종류를 누를 때마다 누르던 자리가
 * 밀린다.
 */
@Composable
internal fun DirectChordOptions(chord: Chord, onSelect: (Chord) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        OptionSection(title = "근음") {
            OptionChips(
                options = PitchName.COMMON,
                selected = PitchName.COMMON.first { it.pitchClass == chord.root.pitchClass },
                labelOf = { it.symbol },
                onSelect = { onSelect(chord.copy(root = it).simplest) },
            )
        }
        OptionSection(title = "베이스") {
            OptionChips(
                options = chord.kind.bassIntervals,
                selected = chord.bassInterval,
                labelOf = { (chord.root + it).symbol },
                onSelect = { onSelect(chord.copy(bassInterval = it)) },
            )
        }
        ChordKind.entries.groupBy { it.stack }.forEach { (stack, kinds) ->
            OptionSection(title = stack.title) {
                OptionChips(
                    options = kinds,
                    selected = chord.kind,
                    labelOf = { it.symbolFrom(chord.changedTo(it).simplest.root) ?: it.text.term },
                    onSelect = { onSelect(chord.changedTo(it).simplest) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun DirectChordOptionsPreview() {
    JellyTubeTheme { DirectChordOptions(chord = Chord(PitchName.COMMON[5], ChordKind.MINOR_7), onSelect = {}) }
}
