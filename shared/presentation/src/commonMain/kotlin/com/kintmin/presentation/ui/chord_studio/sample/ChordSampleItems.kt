package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.representative
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.descriptionOf
import com.kintmin.presentation.ui.chord_studio.text.exampleDescription
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
import com.kintmin.presentation.ui.chord_studio.text.symbols
import com.kintmin.presentation.ui.chord_studio.text.termIn
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

internal fun LazyListScope.chordSampleItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    if (data.feeling != null && data.style != null && data.chords.isEmpty()) {
        item(key = "empty") {
            ChordEmptyView(
                feeling = data.feeling,
                style = data.style,
                soundingSample = data.sounding?.sample,
                sendIntent = sendIntent,
            )
        }
    }
    val exampleStyle = data.style.takeIf { data.feeling == null }
    if (exampleStyle != null) {
        item(key = "example") { SamplesHeader(title = "한 소절로 들어 보기", showDivider = hasOptionsAbove) }
        item(key = "example $exampleStyle") {
            val example = exampleStyle.example
            ChordSampleRow(
                name = "${exampleStyle.label} 한 소절",
                term = example.progression.symbols,
                detail = exampleStyle.exampleDescription,
                isSounding = data.sounding?.sample == example,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(example)) },
                actionText = "변주하기",
                onClickAction = { sendIntent(ChordStudioIntent.OnStartVarying(example)) },
            )
        }
    }
    data.sampleGroups().forEachIndexed { index, group ->
        item(key = group.title) {
            SamplesHeader(
                title = group.title,
                description = group.description,
                showDivider = hasOptionsAbove || index > 0 || exampleStyle != null,
            )
        }
        items(items = group.chords, key = { "${group.title} $it" }) { chord ->
            val sample = ChordSample.Single(chord)
            ChordSampleRow(
                name = chord.text.name,
                term = sample.termIn(data.style),
                detail = data.detailOf(chord),
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                actionText = "화음 보기",
                onClickAction = { sendIntent(ChordStudioIntent.OnClickShowChord(sample)) },
            )
        }
    }
}

private class SampleGroup(val title: String, val description: String, val chords: List<ChordKind>)

private fun ChordStudioUiState.sampleGroups(): List<SampleGroup> = when {
    feeling == null && style == null -> listOf(
        SampleGroup(
            title = "느낌마다 하나씩",
            description = "마음에 드는 소리를 찾으면 그 느낌을 골라 더 들어 보세요. 모두 도에서 시작합니다.",
            chords = ChordFeeling.entries.map { it.representative },
        ),
    ) + chords.groupBy { it.stack }.map { (stack, kinds) -> SampleGroup(stack.title, stack.description, kinds) }
    chords.isEmpty() -> emptyList()
    else -> listOf(
        SampleGroup(
            title = chordsLabel(feeling, style),
            description = style?.descriptionOf("화음") ?: "모두 도에서 시작해 화음의 차이만 들립니다.",
            chords = chords,
        ),
    )
}

/** 이미 고른 것은 되풀이하지 않고, 아직 모르는 것을 적는다. */
private fun ChordStudioUiState.detailOf(chord: ChordKind): String = when {
    style != null -> chord.styleReasons.getValue(style)
    feeling != null -> chord.styles.keys.joinToString { it.label }
    else -> chord.impression.feelings.joinToString { it.label }
}
