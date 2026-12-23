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
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.representative
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordStack
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.progression
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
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
                onSelectStyle = { sendIntent(ChordStudioIntent.OnSelectStyle(it)) },
            )
        }
    }
    data.sampleGroups().forEachIndexed { index, group ->
        item(key = group.title) {
            SamplesHeader(
                title = group.title,
                description = group.description,
                showDivider = hasOptionsAbove || index > 0,
            )
        }
        items(items = group.samples, key = { "${group.title} $it" }) { sample ->
            ChordSampleRow(
                name = sample.text.name,
                term = sample.termIn(data.style),
                detail = data.detailOf(sample),
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                onClickShowChord = { sendIntent(ChordStudioIntent.OnClickShowChord(sample)) },
            )
        }
    }
}

private class SampleGroup(val title: String, val description: String, val samples: List<ChordSample>)

private fun ChordStudioUiState.sampleGroups(): List<SampleGroup> {
    val chordGroups = when {
        feeling == null && style == null -> listOf(
            SampleGroup(
                title = "느낌마다 하나씩",
                description = "마음에 드는 소리를 찾으면 그 느낌을 골라 더 들어 보세요. 모두 도에서 시작합니다.",
                samples = ChordFeeling.entries.map { ChordSample.Single(it.representative) },
            ),
        ) + chords.groupBy { it.stack }.map { (stack, kinds) ->
            SampleGroup(stack.title, stack.description, kinds.map(ChordSample::Single))
        }
        chords.isEmpty() -> emptyList()
        else -> listOf(
            SampleGroup(
                title = chordsLabel(feeling, style),
                description = style?.description ?: "모두 도에서 시작해 화음의 차이만 들립니다.",
                samples = chords.map(ChordSample::Single),
            ),
        )
    }
    return chordGroups + SampleGroup(
        title = "화음을 잇는 방법",
        description = "잇는 규칙이 바뀌면 같은 도에서도 다른 이야기가 됩니다.",
        samples = ChordConnection.entries.map(ChordSample::Connected),
    )
}

/** 이미 고른 것은 되풀이하지 않고, 아직 모르는 것을 적는다. */
private fun ChordStudioUiState.detailOf(sample: ChordSample): String = when (sample) {
    is ChordSample.Connected -> sample.connection.progression
    is ChordSample.Single -> when {
        style != null -> sample.kind.styleReasons.getValue(style)
        feeling != null -> sample.kind.styles.keys.joinToString { it.label }
        else -> sample.kind.impression.feelings.joinToString { it.label }
    }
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
