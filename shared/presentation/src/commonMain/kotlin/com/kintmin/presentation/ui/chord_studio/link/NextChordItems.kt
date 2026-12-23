package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.ChordConnection
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.progression
import com.kintmin.presentation.ui.chord_studio.text.termIn
import com.kintmin.presentation.ui.chord_studio.text.text

internal fun LazyListScope.nextChordItems(
    progression: ChordProgression,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    val style = data.style
    val (favorites, others) = data.nextChords.partition { style == null || style in it.styles }
    item(key = "favorites") {
        SamplesHeader(
            title = "${progression.chords.last().label} 다음에 올 화음",
            description = nextChordsDescription(style, hasFavorites = favorites.isNotEmpty()),
            showDivider = hasOptionsAbove,
        )
    }
    linkRows(favorites, progression, data, sendIntent)
    if (others.isNotEmpty()) {
        item(key = "others") { SamplesHeader(title = "그 밖의 연결", showDivider = favorites.isNotEmpty()) }
        linkRows(others, progression, data, sendIntent)
    }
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

private fun nextChordsDescription(style: ChordStyle?, hasFavorites: Boolean): String = when {
    style == null -> "누르면 앞 화음과 이어서 들려줍니다."
    hasFavorites -> "${style.label}에서 즐겨 쓴 연결입니다. 누르면 앞 화음과 이어서 들려줍니다."
    else -> "이 화음 다음에는 ${style.label}에서 즐겨 쓴 연결이 없습니다."
}

private fun LazyListScope.linkRows(
    nexts: List<LinkedChord>,
    progression: ChordProgression,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    items(items = nexts, key = { "${it.chord}" }) { next ->
        val sample = (progression + next).sampleAt(progression.links.size)
        ChordSampleRow(
            name = sample.text.name,
            term = sample.termIn(data.style),
            detail = next.tags,
            isSounding = data.sounding?.sample == sample,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
            actionText = "잇기",
            onClickAction = { sendIntent(ChordStudioIntent.OnClickLink(next)) },
        )
    }
}

private val LinkedChord.tags: String
    get() = listOf(
        move?.impression?.feelings.orEmpty().joinToString { it.label },
        styles.keys.joinToString { it.label },
    ).filter { it.isNotEmpty() }.joinToString(" · ")
