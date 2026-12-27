package com.kintmin.presentation.ui.chord_studio.tune

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.text.inheritedFeelingText
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text

internal fun LazyListScope.tuneItems(
    varied: ChordSample.Varied,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    val feeling = data.feelingSoFar
    item(key = "header") {
        SamplesHeader(
            title = if (feeling == null) "이 화음에 얹을 멜로디" else "${feeling.label} 느낌의 멜로디",
            description = listOfNotNull(
                inheritedFeelingText(data.theme).takeIf { data.feeling == null && feeling != null },
                "누르면 화음과 함께 들려줍니다.",
            ).joinToString(" "),
            showDivider = hasOptionsAbove,
        )
    }
    // 더 보면 뒤에 이어지기만 하므로 차례가 곧 이름이다.
    itemsIndexed(items = data.tunes, key = { index, _ -> index }) { _, tune ->
        val sample = varied.copy(tune = tune)
        ChordSampleRow(
            name = tune.text.name,
            term = tune.text.term,
            detail = tune.text.reason,
            isSounding = data.sounding?.sample == sample,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
            actionText = "고르기",
            onClickAction = { sendIntent(ChordStudioIntent.OnChooseTune(tune)) },
            mark = "고른 멜로디".takeIf { tune == data.tune },
            picture = {
                remember(sample, data.placement) { singTune(sample, data.placement) }?.let {
                    TuneThumbnail(modifier = Modifier.padding(top = 8.dp), sung = it)
                }
            },
        )
    }
    if (data.hasMoreTunes) {
        item(key = "more") {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                OutlinedButton(
                    onClick = { sendIntent(ChordStudioIntent.OnClickMoreTunes) },
                    colors = JellyTubeButtonColors.secondary(),
                ) {
                    Text("멜로디 더 보기")
                }
            }
        }
    }
}
