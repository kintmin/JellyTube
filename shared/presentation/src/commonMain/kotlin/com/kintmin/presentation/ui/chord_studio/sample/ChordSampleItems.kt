package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordStack
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

internal fun LazyListScope.chordSampleItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    data.sampleGroups().forEachIndexed { index, group ->
        item(key = group.title) {
            SamplesHeader(
                title = group.title,
                description = group.description,
                showDivider = hasOptionsAbove || index > 0,
            )
        }
        items(items = group.samples, key = { it.toString() }) { sample ->
            ChordSampleRow(
                text = sample.text,
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                onClickShowChord = { sendIntent(ChordStudioIntent.OnClickShowChord(sample)) },
            )
        }
    }
}

private class SampleGroup(val title: String, val description: String, val samples: List<ChordSample>)

private fun ChordStudioUiState.sampleGroups(): List<SampleGroup> {
    val chordGroups = if (feeling == null) {
        recommendation.chords.groupBy { it.stack }.map { (stack, kinds) ->
            SampleGroup(stack.title, stack.description, kinds.map(ChordSample::Single))
        }
    } else {
        listOf(
            SampleGroup(
                title = "${feeling.label} 느낌의 화음",
                description = if (recommendation.isEraIgnored) {
                    "고른 시대에는 이 느낌의 화음이 없어 다른 시대에서 골랐습니다."
                } else {
                    "모두 도에서 시작해 화음의 차이만 들립니다."
                },
                samples = recommendation.chords.map(ChordSample::Single),
            ),
        )
    }
    return chordGroups + SampleGroup(
        title = "화음을 잇는 방법",
        description = "잇는 규칙이 바뀌면 같은 도에서도 다른 이야기가 됩니다.",
        samples = ChordConnection.entries.map(ChordSample::Connected),
    )
}

@Composable
private fun SamplesHeader(title: String, description: String, showDivider: Boolean) {
    Column {
        SectionHeader(text = title, showDivider = showDivider)
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun SamplesHeaderPreview() {
    JellyTubeTheme {
        SamplesHeader(
            title = ChordStack.SECONDS.title,
            description = ChordStack.SECONDS.description,
            showDivider = true,
        )
    }
}
