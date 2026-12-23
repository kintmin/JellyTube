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
import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ListenButton
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text

/** 이은 화음을 늘어놓는다. [whole] 은 그 전체를 들려줄 때 울리는 것이다. */
@Composable
internal fun LinkedChordsView(
    progression: ChordProgression,
    whole: ChordSample,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(progression.links.size) { listState.animateScrollToItem(progression.links.lastIndex) }
    LaunchedEffect(data.soundingLink) { data.soundingLink?.let { listState.animateScrollToItem(it) } }
    Row(
        modifier = modifier.fillMaxWidth().padding(start = screenHorizontalMargin, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ListenButton(
            isSounding = data.sounding?.sample == whole,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(whole)) },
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
    val progression = start + recommendNextChords(start).first()
    JellyTubeTheme {
        LinkedChordsView(
            progression = progression,
            whole = ChordSample.Linked(progression),
            data = ChordStudioUiState(
                progression = progression,
                sounding = ChordStudioUiState.Sounding(ChordSample.Linked(progression), index = 1),
            ),
            sendIntent = {},
        )
    }
}
