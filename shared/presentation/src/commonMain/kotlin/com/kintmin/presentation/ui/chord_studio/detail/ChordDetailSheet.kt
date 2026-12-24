package com.kintmin.presentation.ui.chord_studio.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.rule.pitchesIn
import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.ui.chord_studio.ListenButton
import com.kintmin.presentation.ui.chord_studio.text.barLabel
import com.kintmin.presentation.ui.chord_studio.text.progression
import com.kintmin.presentation.ui.chord_studio.text.termIn
import com.kintmin.presentation.ui.chord_studio.text.text

/** [chords] 는 차례로 울릴 화음들의 건반이다. [placement] 이 있으면 거기에 붙일 수 있다. */
@Composable
internal fun ChordDetailSheet(
    sample: ChordSample.Plain,
    style: ChordStyle?,
    chords: List<List<Pitch>>,
    pressed: List<Pitch>,
    isSounding: Boolean,
    onClickPlay: () -> Unit,
    onClickStart: (() -> Unit)?,
    placement: ChordPlacement?,
    onClickPaste: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        ChordDetailView(
            modifier = Modifier.weight(1f, fill = false).keepScrollInsideSheet().verticalScroll(rememberScrollState()),
            sample = sample,
            style = style,
            chords = chords,
            pressed = pressed,
            isSounding = isSounding,
            onClickPlay = onClickPlay,
        )
        ChordDetailActions(onClickStart = onClickStart, placement = placement, onClickPaste = onClickPaste)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordDetailActions(onClickStart: (() -> Unit)?, placement: ChordPlacement?, onClickPaste: () -> Unit) {
    if (onClickStart == null && placement == null) return
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 글자가 다 들어갈 너비로 줄을 나눠야 큰 글자에서 잘리지 않고 버튼째 줄을 넘긴다.
        val buttonModifier = Modifier.weight(1f).width(IntrinsicSize.Max).height(48.dp)
        val startText = @Composable { Text(text = "이 화음으로 시작하기", maxLines = 1) }
        when {
            onClickStart == null -> Unit
            placement == null -> Button(modifier = buttonModifier, onClick = onClickStart) { startText() }
            else -> OutlinedButton(
                modifier = Modifier.height(48.dp),
                colors = JellyTubeButtonColors.secondary(),
                onClick = onClickStart,
            ) { startText() }
        }
        if (placement != null) {
            Button(modifier = buttonModifier, onClick = onClickPaste) { Text(text = "${placement.barLabel}에 붙이기", maxLines = 1) }
        }
    }
}

@Composable
internal fun ChordDetailView(
    sample: ChordSample.Plain,
    style: ChordStyle?,
    chords: List<List<Pitch>>,
    pressed: List<Pitch>,
    isSounding: Boolean,
    onClickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = sample.text
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = text.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = sample.termIn(style),
                    style = MaterialTheme.typography.bodyMedium,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
            ListenButton(isSounding = isSounding, onClick = onClickPlay)
        }
        PianoKeyboardView(chords = chords, pressed = pressed)
        when (sample) {
            is ChordSample.Single -> {
                // 설명은 도에서 시작한 음 이름을 말한다.
                if (sample.chord.root == PitchName(PitchLetter.C)) {
                    Text(text = text.reason, style = MaterialTheme.typography.bodyMedium)
                } else {
                    ChordFact(label = "도에서 시작했을 때", value = text.reason)
                }
                ChordFactsView(chord = sample.chord)
            }

            is ChordSample.Connected -> {
                Text(text = text.reason, style = MaterialTheme.typography.bodyMedium)
                ChordFact(label = "이은 화음", value = sample.connection.progression)
            }

            is ChordSample.Linked -> {
                val link = sample.progression.links.last()
                if (link.move == null) {
                    // 화음 자체의 설명은 도에서 시작한 음 이름을 말하므로 옮긴 화음에는 쓰지 않는다.
                    ChordFactsView(chord = link.chord, previous = sample.progression.allChords.dropLast(1).lastOrNull())
                } else {
                    Text(text = text.reason, style = MaterialTheme.typography.bodyMedium)
                    ChordMoveFactsView(link = link)
                }
            }
        }
    }
}

@Preview
@Composable
private fun ChordDetailActionsPreview() {
    JellyTubeTheme {
        ChordDetailActions(
            onClickStart = {},
            placement = ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0),
            onClickPaste = {},
        )
    }
}

@Preview
@Composable
private fun ChordDetailViewPreview() {
    val sample = ChordSample.Single(ChordKind.DIMINISHED_7)
    val chords = sample.pitchesIn(placement = null)
    JellyTubeTheme {
        ChordDetailView(sample, style = null, chords = chords, pressed = chords.first(), isSounding = false, onClickPlay = {})
    }
}

@Preview
@Composable
private fun ChordDetailViewConnectedPreview() {
    val sample = ChordSample.Connected(ChordConnection.NEO_RIEMANNIAN)
    val chords = sample.pitchesIn(placement = null)
    JellyTubeTheme {
        ChordDetailView(sample, style = null, chords = chords, pressed = chords[1], isSounding = true, onClickPlay = {})
    }
}

@Preview
@Composable
private fun ChordDetailViewLinkedPreview() {
    val start = ChordProgression(ChordKind.MAJOR)
    val sample = (start + recommendNextChords(start).first()).sampleAt(1)
    val chords = sample.pitchesIn(placement = null)
    JellyTubeTheme {
        ChordDetailView(sample, style = null, chords = chords, pressed = chords.last(), isSounding = false, onClickPlay = {})
    }
}
