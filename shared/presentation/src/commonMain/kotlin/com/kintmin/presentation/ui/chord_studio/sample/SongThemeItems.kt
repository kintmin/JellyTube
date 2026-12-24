package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.hasMelody
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.listeningText
import com.kintmin.presentation.ui.chord_studio.text.offBarMarkOf
import com.kintmin.presentation.ui.chord_studio.text.textOf
import com.kintmin.presentation.ui.chord_studio.tune.TuneThumbnail

internal fun LazyListScope.songThemeItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    item(key = "themes") {
        SamplesHeader(
            title = "테마마다 한 곡씩",
            description = descriptionIn(data.placement),
            showDivider = hasOptionsAbove,
        )
    }
    items(items = SongTheme.entries, key = { it.name }) { theme ->
        val song = remember(data.placement, data.theme, data.progression) { data.songOf(theme) }
        val (name, term, reason) = theme.textOf(song)
        ChordSampleRow(
            name = name,
            term = term,
            detail = reason,
            isSounding = data.sounding?.sample == song,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(song)) },
            actionText = "고르기",
            onClickAction = { sendIntent(ChordStudioIntent.OnChooseTheme(theme)) },
            mark = data.placement?.offBarMarkOf(song.variation.pattern),
            picture = {
                remember(song) { singTune(song, data.placement) }?.let {
                    TuneThumbnail(modifier = Modifier.padding(top = 8.dp), sung = it)
                }
            },
        )
    }
}

/** 만들던 곡에서는 그 곡의 빠르기로 치고, 이미 멜로디가 있으면 새로 얹는 대신 그 멜로디에 화음을 깐다. */
private fun descriptionIn(placement: ChordPlacement?): String {
    val hasMelody = placement?.hasMelody == true
    val decided = listOfNotNull(
        "화음",
        "보이싱",
        "치는 방식",
        "빠르기".takeIf { placement == null },
        "세기",
        "멜로디".takeIf { !hasMelody },
    )
    val sentences = listOfNotNull(
        placement.listeningText,
        "멜로디에 어울리는 화음을 멜로디가 끝날 때까지 깝니다.".takeIf { hasMelody },
        "고르면 ${decided.joinToString()}가 함께 정해지고, 하나씩 바꿀 수 있습니다.",
    )
    return sentences.joinToString(" ")
}
