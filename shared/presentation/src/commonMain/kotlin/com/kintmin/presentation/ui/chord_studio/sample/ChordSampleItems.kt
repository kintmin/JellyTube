package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.recommendTriads
import com.kintmin.domain.chord_studio.rule.representative
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.descriptionOf
import com.kintmin.presentation.ui.chord_studio.text.exampleDescription
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.offBarMarkOf
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
import com.kintmin.presentation.ui.chord_studio.text.symbols
import com.kintmin.presentation.ui.chord_studio.text.termIn
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

private const val MAX_TRIADS = 5
private const val STARTS_IN_SONG = "화음마다 만들던 곡에 가장 어울리는 음에서 시작합니다."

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
                data = data,
                sendIntent = sendIntent,
            )
        }
    }
    val exampleStyle = data.exampleStyle
    if (exampleStyle != null) styleExampleItems(exampleStyle, data, hasOptionsAbove, sendIntent)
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
            val text = chord.kind.text
            ChordSampleRow(
                name = if (group.isByRoot) chord.label else text.name,
                term = if (group.isByRoot) text.term else sample.termIn(data.style),
                detail = if (group.isByRoot) text.name else data.detailOf(chord.kind),
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                actionText = "시작",
                onClickAction = { sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(chord))) },
            )
        }
    }
}

/** 고른 시대나 장르의 화음과 잇는 법, 치는 법을 한꺼번에 들려준다. */
internal fun LazyListScope.styleExampleItems(
    style: ChordStyle,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    item(key = "example") { SamplesHeader(title = "한 소절로 들어 보기", showDivider = hasOptionsAbove) }
    item(key = "example $style") {
        val example = style.example.let { it.copy(progression = data.inSong(it.progression)) }
        ChordSampleRow(
            name = "${style.label} 한 소절",
            term = example.progression.symbols,
            detail = style.exampleDescription,
            isSounding = data.sounding?.sample == example,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(example)) },
            actionText = "변주하기",
            onClickAction = { sendIntent(ChordStudioIntent.OnStartVarying(example)) },
            mark = data.placement?.offBarMarkOf(example.variation.pattern),
        )
    }
}

/** [isByRoot] 는 종류가 몇 가지뿐이라 시작음으로 불러야 구별되는 묶음이다. */
private class SampleGroup(val title: String, val description: String, val chords: List<Chord>, val isByRoot: Boolean = false)

private fun ChordStudioUiState.sampleGroups(): List<SampleGroup> = when {
    feeling == null && style == null -> listOfNotNull(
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
    chords.isEmpty() -> emptyList()
    else -> listOf(
        SampleGroup(
            title = chordsLabel(feeling, style),
            description = style?.descriptionOf("화음")
                ?: if (melody == null) "모두 ${start.symbol}에서 시작해 화음의 차이만 들립니다." else STARTS_IN_SONG,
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
