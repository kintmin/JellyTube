package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ListenButton
import com.kintmin.presentation.ui.chord_studio.animateScrollToShow
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text

/** 이은 화음을 늘어놓는다. 잇는 동안에는 바꿀 화음이나 맨 뒤에 이을 자리를 고르고, 그 밖에는 누르면 그 화음을 자세히 보인다. */
@Composable
internal fun LinkedChordsView(
    varied: ChordSample.Varied,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progression = varied.progression
    val count = progression.links.size
    val isLinking = data.stage == Stage.LINKING
    // 한꺼번에 이을 화음을 들어 보는 동안에는 이은 화음 뒤의 여러 자리가 차례로 울린다.
    val soundingLink = data.soundingLink?.coerceAtMost(count)
    // 테마를 고르면 여러 화음이 한꺼번에 생기므로 첫 화음부터 보이고, 그 뒤에 이은 것이 있을 때만 끝을 보인다.
    val (listState, firstCount) = key(data.theme) { rememberLazyListState() to remember { count } }
    val shown = soundingLink ?: data.selectedLink ?: count.takeIf { it > firstCount }
    LaunchedEffect(shown) { if (shown != null) listState.animateScrollToShow(shown) }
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
            itemsIndexed(progression.links) { index, link ->
                LinkedChordCard(
                    // 너비로 길이를 보인다. 짧은 화음은 이름이 잘리더라도 기호는 다 보인다.
                    modifier = if (link.halves == 1) {
                        Modifier.widthIn(min = 72.dp).width(IntrinsicSize.Min)
                    } else {
                        Modifier.widthIn(min = 48.dp * link.halves)
                    },
                    symbol = link.chord.label,
                    name = link.text.name,
                    isSelected = if (isLinking) index == data.selectedLink else null,
                    isSounding = index == soundingLink,
                    onClick = {
                        sendIntent(
                            if (isLinking) {
                                ChordStudioIntent.OnSelectLink(index)
                            } else {
                                ChordStudioIntent.OnClickShowChord(progression.sampleAt(index))
                            },
                        )
                    },
                )
            }
            if (isLinking) {
                item {
                    LinkedChordCard(
                        symbol = null,
                        name = "다음 화음",
                        isSelected = data.selectedLink == null,
                        isSounding = soundingLink == count,
                        onClick = { sendIntent(ChordStudioIntent.OnSelectLink(null)) },
                    )
                }
            }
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
                stage = Stage.LINKING,
                progression = varied.progression,
                selectedLink = 0,
                sounding = ChordStudioUiState.Sounding(varied, index = 1),
            ),
            sendIntent = {},
        )
    }
}
