package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.domain.chord_studio.rule.suits
import com.kintmin.musictheory.ChordConnection
import com.kintmin.presentation.extension.ChordText
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.LinkingUnit
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.sample.styleExampleItems
import com.kintmin.presentation.ui.chord_studio.text.approachText
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.emptyCombinationOf
import com.kintmin.presentation.ui.chord_studio.text.inheritedFeelingText
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.listeningText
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
    if (data.linkingUnit == LinkingUnit.PHRASE) return phraseItems(data, hasOptionsAbove, sendIntent)
    val feeling = data.linkingFeeling
    val style = data.style
    val replaced = data.selectedLink?.let(progression.chords::get)
    val last = progression.allChords.last().label
    val (matching, others) = data.nextChords
    val exampleStyle = data.exampleStyle.takeIf { data.stage == Stage.CHOOSING }
    if (exampleStyle != null) styleExampleItems(exampleStyle, data, hasOptionsAbove, sendIntent)
    approachItems(progression, data, hasOptionsAbove, sendIntent)
    item(key = "matching") {
        SamplesHeader(
            title = when {
                replaced != null -> "${replaced.label} 대신 올 ${chordsLabel(feeling, style)}"
                feeling == null && style == null -> "$last 다음에 올 화음"
                style == null -> "${feeling.label} 느낌으로 이어 가기"
                else -> "${chordsLabel(feeling, style)}으로 이어 가기"
            },
            description = data.nextChordsDescription(),
            showDivider = hasOptionsAbove || exampleStyle != null || data.approaches.isNotEmpty(),
        )
    }
    linkRows(matching, progression, data, sendIntent)
    if (others.isNotEmpty()) {
        item(key = "others") {
            SamplesHeader(
                title = when {
                    replaced != null -> if (style == null) "다른 느낌의 화음" else "그 밖의 화음"
                    style == null -> "다른 느낌으로 넘어가기"
                    else -> "그 밖의 연결"
                },
                showDivider = true,
            )
        }
        linkRows(others, progression, data, sendIntent)
    }
    // 모두 도에서 시작하는 예라 만들던 곡의 조와 어긋난다.
    if (replaced == null && data.melody == null) connectionItems(data, sendIntent)
}

/** 다음 화음으로 끌고 가는 화음. 느낌이 아니라 다음 화음이 정하는 것이라, 고른 느낌이나 장르로 가리지 않는다. */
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

private fun ChordStudioUiState.nextChordsDescription(): String {
    if (feeling != null && style != null && nextChords.matching.isEmpty()) {
        val reason = emptyCombinationOf(feeling, style)?.reason
            ?: "같은 화음도 앞에 무엇이 왔느냐에 따라 느낌과 쓰임이 달라집니다."
        val place = if (selectedLink == null) "이 화음 다음에 이을" else "이 자리에 올"
        return "$place ${chordsLabel(feeling, style)}이 없습니다. $reason"
    }
    val origin = when {
        style != null -> "${style.label}에서 즐겨 쓴 화음과 연결입니다."
        feeling == null && linkingFeeling != null -> inheritedFeelingText(themeSoFar)
        else -> null
    }
    return listOfNotNull(origin, listeningText).joinToString(" ")
}

/** 고르는 자리에 놓을 것을 누르면 들리는 것. */
internal val ChordStudioUiState.listeningText: String
    get() = when {
        stage == Stage.CHOOSING -> placement.listeningText
        selectedLink == null -> "누르면 앞 화음과 이어서 들려줍니다."
        else -> "누르면 앞뒤 화음과 이어서 들려줍니다."
    }

private fun LazyListScope.linkRows(
    nexts: List<LinkedChord>,
    progression: ChordProgression,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    textOf: (LinkedChord) -> ChordText = { ChordText(name = it.text.name, term = it.term, reason = it.tags) },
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

private val LinkedChord.tags: String
    get() = listOf(impression.feelings.joinToString { it.label }, styles.keys.joinToString { it.label })
        .filter { it.isNotEmpty() }
        .joinToString(" · ")
