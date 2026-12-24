package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ListenButton
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text

/** 이은 화음을 늘어놓는다. */
@Composable
internal fun LinkedChordsView(
    varied: ChordSample.Varied,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progression = varied.progression
    // 테마를 고르면 여러 화음이 한꺼번에 생기므로 첫 화음부터 보이고, 그 뒤에 이은 것이 있을 때만 끝을 보인다.
    val (listState, firstCount) = key(data.theme) { rememberLazyListState() to remember { progression.links.size } }
    LaunchedEffect(progression.links.size) {
        if (progression.links.size > firstCount) listState.animateScrollToItem(progression.links.lastIndex)
    }
    LaunchedEffect(data.soundingLink) { data.soundingLink?.let { listState.animateScrollToItem(it) } }
    Row(
        modifier = modifier.fillMaxWidth().padding(start = screenHorizontalMargin, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ListenButton(
            isSounding = data.sounding?.sample == varied,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(varied)) },
            description = "처음부터 듣기",
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(progression.chords) { index, chord ->
                LinkedChordCard(
                    symbol = chord.label,
                    name = progression.links[index].text.name,
                    isSounding = index == data.soundingLink,
                    onClick = { sendIntent(ChordStudioIntent.OnClickShowChord(progression.sampleAt(index))) },
                )
            }
        }
    }
}

@Composable
private fun LinkedChordCard(symbol: String, name: String, isSounding: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.semantics { if (isSounding) stateDescription = "재생 중" },
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = if (isSounding) BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary) else CardDefaults.outlinedCardBorder(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(text = symbol, style = MaterialTheme.typography.titleMedium)
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

@Preview
@Composable
private fun LinkedChordsViewPreview() {
    val start = ChordProgression(ChordKind.MAJOR)
    val varied = ChordSample.Varied(start + recommendNextChords(start).first(), ChordVariation())
    JellyTubeTheme {
        LinkedChordsView(
            varied = varied,
            data = ChordStudioUiState(
                progression = varied.progression,
                sounding = ChordStudioUiState.Sounding(varied, index = 1),
            ),
            sendIntent = {},
        )
    }
}
