package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.suits
import com.kintmin.musictheory.ChordConnection
import com.kintmin.presentation.extension.ChordText
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.sample.directChordItem
import com.kintmin.presentation.ui.chord_studio.text.approachText
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.inheritedFeelingText
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.listeningText
import com.kintmin.presentation.ui.chord_studio.text.noRoomText
import com.kintmin.presentation.ui.chord_studio.text.progression
import com.kintmin.presentation.ui.chord_studio.text.term
import com.kintmin.presentation.ui.chord_studio.text.text

/** [progression] 뒤에 이을 화음이나, 고른 화음 대신 올 화음. */
internal fun LazyListScope.nextChordItems(
    progression: ChordProgression,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    when (data.choosingWay) {
        ChoosingWay.PHRASE -> return phraseItems(data, hasOptionsAbove, sendIntent)
        ChoosingWay.DIRECT -> return directChordItem(data, sendIntent)
        ChoosingWay.CHORD -> Unit
    }
    val feeling = data.feelingSoFar
    val replaced = data.selectedLink?.let(progression.chords::get)
    val last = progression.allChords.last().label
    val (matching, others) = data.nextChords
    approachItems(progression, data, hasOptionsAbove, sendIntent)
    item(key = "matching") {
        SamplesHeader(
            title = when {
                replaced != null -> "${replaced.label} 대신 올 ${chordsLabel(feeling)}"
                feeling == null -> "$last 다음에 올 화음"
                else -> "${feeling.label} 느낌으로 이어 가기"
            },
            description = data.direction?.noRoomText?.takeIf { matching.isEmpty() } ?: data.nextsDescription,
            showDivider = hasOptionsAbove || data.approaches.isNotEmpty(),
        )
    }
    linkRows(matching, progression, data, sendIntent)
    if (others.isNotEmpty()) {
        item(key = "others") {
            SamplesHeader(title = if (replaced != null) "다른 느낌의 화음" else "다른 느낌으로 넘어가기", showDivider = true)
        }
        linkRows(others, progression, data, sendIntent)
    }
    // 모두 도에서 시작하는 예라 만들던 곡의 조와 어긋난다.
    if (replaced == null && data.melody == null) connectionItems(data, sendIntent)
}

/** 다음 화음으로 끌고 가는 화음. 느낌이 아니라 다음 화음이 정하는 것이라, 고른 느낌으로 가리지 않는다. */
private fun LazyListScope.approachItems(
    progression: ChordProgression,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    val next = data.selectedLink?.let { progression.chords.getOrNull(it + 1) } ?: return
    if (data.approaches.isEmpty()) return
    item(key = "approaches") {
        SamplesHeader(
            title = "${next.label} 쪽으로 끌고 가기",
            description = "다음 화음에서 풀리려는 속7화음을 이 자리에만 놓습니다.",
            showDivider = hasOptionsAbove,
        )
    }
    data.approaches.forEach { (way, link) ->
        linkRows(listOf(link), progression, data, sendIntent) { way.approachText.copy(term = "${it.chord.label}, ${way.text.term}") }
    }
}

private fun LazyListScope.connectionItems(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    item(key = "connections") {
        SamplesHeader(
            title = "화음을 잇는 방법",
            description = "잇는 규칙이 바뀌면 같은 도에서도 다른 이야기가 됩니다.",
            showDivider = true,
        )
    }
    items(items = ChordConnection.entries, key = { it.name }) { connection ->
        val sample = ChordSample.Connected(connection)
        ChordSampleRow(
            name = connection.text.name,
            term = connection.text.term,
            detail = connection.progression,
            isSounding = data.sounding?.sample == sample,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
            actionText = "화음 보기",
            onClickAction = { sendIntent(ChordStudioIntent.OnClickShowChord(sample)) },
        )
    }
}

/** 고르지 않은 느낌을 따르거나 만들던 곡의 앞 화음에 이을 때만 있는 말. */
internal val ChordStudioUiState.nextsDescription: String?
    get() = listOfNotNull(
        inheritedFeelingText(themeSoFar).takeIf { feeling == null && feelingSoFar != null },
        placement.listeningText.takeIf { stage == Stage.CHOOSING },
    ).joinToString(" ").ifEmpty { null }

private fun LazyListScope.linkRows(
    nexts: List<LinkedChord>,
    progression: ChordProgression,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    textOf: (LinkedChord) -> ChordText = { ChordText(name = it.text.name, term = it.term, reason = it.feelings) },
) {
    items(items = nexts, key = { "${it.chord}" }) { next ->
        val preview = remember(progression, data.varied, data.placement, data.selectedLink, next) { data.previewOf(next) }
        val (name, term, detail) = textOf(next)
        ChordSampleRow(
            name = name,
            term = term,
            detail = detail,
            isSounding = data.sounding?.let { it.sample == preview } == true,
            onClick = { sendIntent(ChordStudioIntent.OnClickNext(next)) },
            actionText = if (data.selectedLink == null) "잇기" else "바꾸기",
            onClickAction = { sendIntent(ChordStudioIntent.OnClickLink(next)) },
            mark = "멜로디에 어울림".takeIf { data.melody?.let(next.chord::suits) == true },
        )
    }
}

private val LinkedChord.feelings: String get() = impression.feelings.joinToString { it.label }
