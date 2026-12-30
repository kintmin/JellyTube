package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.recommendTriads
import com.kintmin.domain.chord_studio.rule.representative
import com.kintmin.musictheory.Chord
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.term
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

private const val MAX_TRIADS = 5
private const val STARTS_IN_SONG = "화음마다 만들던 곡에 가장 어울리는 음에서 시작합니다."

internal fun LazyListScope.chordSampleItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    if (data.choosingWay == ChoosingWay.DIRECT) return directChordItem(data, sendIntent)
    data.sampleGroups().forEachIndexed { index, group ->
        item(key = group.title) {
            SamplesHeader(
                title = group.title,
                description = group.description,
                showDivider = hasOptionsAbove || index > 0,
            )
        }
        items(items = group.chords, key = { "${group.title} $it" }) { chord ->
            val sample = ChordSample.Single(chord)
            val text = chord.kind.text
            ChordSampleRow(
                name = if (group.isByRoot) chord.label else text.name,
                term = if (group.isByRoot) text.term else sample.term,
                detail = if (group.isByRoot) text.name else chord.kind.impression.feelings.joinToString { it.label },
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                actionText = "시작",
                onClickAction = { sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(chord))) },
            )
        }
    }
}

/** [isByRoot] 는 종류가 몇 가지뿐이라 시작음으로 불러야 구별되는 묶음이다. */
private class SampleGroup(val title: String, val description: String, val chords: List<Chord>, val isByRoot: Boolean = false)

private fun ChordStudioUiState.sampleGroups(): List<SampleGroup> = if (feeling == null) {
    listOfNotNull(
        melody?.let(::recommendTriads)?.take(MAX_TRIADS)?.takeIf { it.isNotEmpty() }?.let { triads ->
            SampleGroup(
                title = "멜로디에 어울리는 화음",
                description = "함께 울릴 멜로디의 음을 많이 담은 3화음입니다. 잘 어울리는 것이 먼저입니다.",
                chords = triads,
                isByRoot = true,
            )
        },
        SampleGroup(
            title = "느낌마다 하나씩",
            description = "마음에 드는 소리를 찾으면 그 느낌을 골라 더 들어 보세요. " +
                if (melody == null) "모두 ${start.symbol}에서 시작합니다." else STARTS_IN_SONG,
            chords = ChordFeeling.entries.map { chordOf(it.representative) },
        ),
    ) + chords.groupBy { it.kind.stack }.map { (stack, members) -> SampleGroup(stack.title, stack.description, members) }
} else {
    listOf(
        SampleGroup(
            title = chordsLabel(feeling),
            description = if (melody == null) "모두 ${start.symbol}에서 시작해 화음의 차이만 들립니다." else STARTS_IN_SONG,
            chords = chords,
        ),
    )
}
