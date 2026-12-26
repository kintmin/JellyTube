package com.kintmin.presentation.ui.chord_studio.tune

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ListenButton
import com.kintmin.presentation.ui.chord_studio.text.barLabelAt
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.labelIn

/** 얹은 멜로디를 마디마다 보고 뼈대 음을 옮긴다. */
@Composable
internal fun TuneEditorView(
    varied: ChordSample.Varied,
    sung: SungTune,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chords = varied.progression.chords
    fun chordsAt(bar: Int) = sung.skeleton[bar].chordIndices.joinToString(" ") { chords[it].label }
    fun barName(bar: Int) = "${data.placement.barLabelAt(bar)}, ${chordsAt(bar)}"
    fun noteName(bar: Int) = sung.skeleton[bar].run { labelIn(chords[chordIndices.first()]) }

    Column(modifier = modifier.padding(top = 8.dp)) {
        Row(modifier = Modifier.padding(start = screenHorizontalMargin), verticalAlignment = Alignment.CenterVertically) {
            ListenButton(
                isSounding = data.sounding?.sample == varied,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(varied)) },
                description = "처음부터 듣기",
            )
            TuneScoreView(
                modifier = Modifier.weight(1f),
                sung = sung,
                selectedBar = data.selectedBar,
                soundingBar = data.sounding?.takeIf { it.sample == varied }?.bar,
                chordsOf = ::chordsAt,
                descriptionOf = { "${barName(it)}, 뼈대 음 ${noteName(it)}" },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectBar(it)) },
            )
        }
        val selectedBar = data.selectedBar
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(top = 8.dp),
            text = if (selectedBar == null) {
                "마디를 누르면 그 마디만 고칩니다."
            } else {
                "가로줄이 뼈대 음입니다. 옮기면 사이의 음도 따라갑니다."
            },
            style = MaterialTheme.typography.bodySmall,
            color = JellyTubeTheme.colors.contentMuted,
        )
        if (selectedBar != null) {
            val selected = sung.skeleton[selectedBar]
            SkeletonRow(
                barName = barName(selectedBar),
                noteName = noteName(selectedBar),
                canMoveUp = selected.midi < selected.choices.last(),
                canMoveDown = selected.midi > selected.choices.first(),
                onMove = { sendIntent(ChordStudioIntent.OnMoveSkeleton(it)) },
            )
            AccentTextButton(
                modifier = Modifier.padding(horizontal = 8.dp),
                text = "멜로디 전체 바꾸기",
                onClick = { sendIntent(ChordStudioIntent.OnSelectBar(null)) },
            )
        }
    }
}

@Preview
@Composable
private fun TuneEditorViewPreview() {
    val chords = ChordGenre.POP.example
    val varied = chords.copy(tune = recommendTunes(chords, placement = null, feeling = null, count = 1).first())
    JellyTubeTheme {
        TuneEditorView(
            varied = varied,
            sung = checkNotNull(singTune(varied, placement = null)),
            data = ChordStudioUiState(progression = varied.progression, tune = varied.tune, selectedBar = 1),
            sendIntent = {},
        )
    }
}
