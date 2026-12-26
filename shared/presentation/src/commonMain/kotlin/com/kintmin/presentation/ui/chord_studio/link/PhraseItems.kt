package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.text.inheritedFeelingText
import com.kintmin.presentation.ui.chord_studio.text.textIn

/** 맨 뒤에 한꺼번에 이을 화음. */
internal fun LazyListScope.phraseItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    item(key = "phrases") {
        SamplesHeader(
            title = "뒤에 이을 흐름",
            description = listOfNotNull(
                inheritedFeelingText(data.themeSoFar).takeIf { data.feeling == null && data.feelingSoFar != null },
                data.listeningText,
            ).joinToString(" "),
            showDivider = hasOptionsAbove,
        )
    }
    items(items = data.phrases, key = { it.flow?.name ?: it.goal.name }) { phrase ->
        val text = phrase.textIn(data.themeSoFar)
        val preview = remember(data.varied, data.placement, phrase) { data.previewOf(phrase) }
        ChordSampleRow(
            name = text.name,
            term = text.term,
            detail = text.reason,
            isSounding = data.sounding?.let { it.sample == preview } == true,
            onClick = { sendIntent(ChordStudioIntent.OnClickPhrase(phrase)) },
            actionText = "잇기",
            onClickAction = { sendIntent(ChordStudioIntent.OnLinkPhrase(phrase)) },
        )
    }
}
