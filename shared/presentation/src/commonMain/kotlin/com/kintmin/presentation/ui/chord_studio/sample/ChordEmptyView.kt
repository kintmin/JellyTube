package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.emptyCombinationOf
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.symbols

/** 느낌과 시대, 장르에 모두 맞는 화음이 없을 때. */
@Composable
internal fun ChordEmptyView(
    feeling: ChordFeeling,
    style: ChordStyle,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val combination = emptyCombinationOf(feeling, style)
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyStateView(
            modifier = Modifier.padding(bottom = 16.dp),
            icon = Icons.Rounded.MusicOff,
            title = "${chordsLabel(feeling, style)}은 없습니다",
            description = combination?.reason,
        )
        combination?.example?.let { example ->
            val progression = data.inSong(example.progression)
            val varied = example.variation?.let { ChordSample.Varied(progression, it) }
            val sample = varied ?: ChordSample.Linked(progression)
            ChordSampleRow(
                name = example.name,
                term = example.term,
                detail = progression.symbols,
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                actionText = if (varied == null) "이어 가기" else "변주하기",
                onClickAction = {
                    sendIntent(
                        if (varied == null) {
                            ChordStudioIntent.OnStartLinking(progression)
                        } else {
                            ChordStudioIntent.OnStartVarying(varied)
                        },
                    )
                },
            )
        }
        combination?.elsewhere?.let { elsewhere ->
            Button(onClick = { sendIntent(ChordStudioIntent.OnSelectStyle(elsewhere)) }) { Text("${elsewhere.label}에서 듣기") }
        }
        TextButton(
            onClick = { sendIntent(ChordStudioIntent.OnSelectStyle(null)) },
            colors = JellyTubeButtonColors.text(),
        ) {
            Text(if (style is ChordEra) "시대 가리지 않기" else "장르 가리지 않기")
        }
    }
}

@Preview
@Composable
private fun ChordEmptyViewPreview() {
    JellyTubeTheme {
        ChordEmptyView(
            feeling = ChordFeeling.SCARY,
            style = ChordEra.IMPRESSIONIST,
            data = ChordStudioUiState(),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordEmptyViewExamplePreview() {
    JellyTubeTheme {
        ChordEmptyView(
            feeling = ChordFeeling.SAD,
            style = ChordEra.CLASSICAL,
            data = ChordStudioUiState(),
            sendIntent = {},
        )
    }
}
