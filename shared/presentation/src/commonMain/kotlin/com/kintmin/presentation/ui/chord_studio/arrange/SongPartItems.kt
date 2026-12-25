package com.kintmin.presentation.ui.chord_studio.arrange

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.text.textAt
import kotlin.time.Duration.Companion.milliseconds

/** 한 곡으로 펼친 구간들. */
internal fun LazyListScope.songPartItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    val parts = data.arranged?.parts ?: return
    val score = data.arrangedScore ?: return
    val lengthTick = score.chordSections.last().endTick
    // 만들던 곡에 붙이면 그 곡의 빠르기로 울린다.
    val lengthMs = score.copy(bpm = data.placement?.score?.bpm ?: score.bpm).msOf(lengthTick)
    item(key = "header") {
        SamplesHeader(
            title = "곡의 구간",
            description = "${score.barsIn(lengthTick)}마디, ${lengthMs.milliseconds.to_hh_colon_mm_colon_ss()}입니다. " +
                "누르면 거기서부터 들려줍니다.",
            showDivider = hasOptionsAbove,
        )
    }
    items(count = parts.size, key = { it }) { index ->
        val text = parts.textAt(index, data.songForm)
        ChordSampleRow(
            name = text.name,
            term = text.term,
            detail = "${score.barsIn(score.chordSections[index].lengthTick)}마디. ${text.reason}",
            isSounding = data.soundingPart == index,
            onClick = { sendIntent(ChordStudioIntent.OnClickPart(index)) },
        )
    }
}

private fun MelodyScore.barsIn(ticks: Int): Int = (ticks + ticksPerBar - 1) / ticksPerBar
