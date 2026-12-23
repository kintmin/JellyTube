package com.kintmin.presentation.ui.chord_studio.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEvidence
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.progression
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
import com.kintmin.presentation.ui.chord_studio.text.termIn
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

@Composable
internal fun ChordDetailSheet(
    sample: ChordSample,
    style: ChordStyle?,
    pressed: List<Pitch>,
    isSounding: Boolean,
    onClickPlay: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        ChordDetailView(
            modifier = Modifier.keepScrollInsideSheet().verticalScroll(rememberScrollState()),
            sample = sample,
            style = style,
            pressed = pressed,
            isSounding = isSounding,
            onClickPlay = onClickPlay,
        )
    }
}

@Composable
internal fun ChordDetailView(
    sample: ChordSample,
    style: ChordStyle?,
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
        PianoKeyboardView(chords = sample.chords, pressed = pressed)
        Text(text = text.reason, style = MaterialTheme.typography.bodyMedium)
        when (sample) {
            is ChordSample.Single -> ChordFacts(kind = sample.kind, notes = pressed)
            is ChordSample.Connected -> ChordFact(label = "이은 화음", value = sample.connection.progression)
        }
    }
}

@Composable
private fun ListenButton(isSounding: Boolean, onClick: () -> Unit) {
    FilledIconButton(modifier = Modifier.size(56.dp), onClick = onClick) {
        Icon(
            imageVector = if (isSounding) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = if (isSounding) "멈추기" else "듣기",
        )
    }
}

@Composable
private fun ChordFacts(kind: ChordKind, notes: List<Pitch>) {
    val impression = kind.impression
    val evidences = (kind.styles.values + impression.evidence).distinct().sorted()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ChordFact(modifier = Modifier.weight(1f), label = "구성음", value = notes.joinToString { it.label })
            ChordFact(modifier = Modifier.weight(1f), label = "쌓는 방식", value = kind.stack.title)
        }
        if (kind.tritoneCount > 0) {
            ChordFact(
                label = "트라이톤 ${kind.tritoneCount}개",
                value = "정확히 반 옥타브 떨어진 두 음입니다. 어딘가로 옮겨 가고 싶은 긴장을 만듭니다.",
            )
        }
        ChordFact(
            label = "느낌",
            value = impression.feelings.joinToString { it.label },
            evidence = impression.evidence,
        )
        kind.styles.forEach { (style, evidence) ->
            ChordFact(label = style.label, value = kind.styleReasons.getValue(style), evidence = evidence)
        }
        ChordFact(
            label = "근거",
            value = evidences.joinToString("\n") { "${it.label}: ${it.description}" },
        )
    }
}

@Composable
private fun ChordFact(label: String, value: String, modifier: Modifier = Modifier, evidence: ChordEvidence? = null) {
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                modifier = Modifier.weight(1f),
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
            if (evidence != null) {
                Text(
                    text = evidence.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
        }
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun ChordDetailViewPreview() {
    val sample = ChordSample.Single(ChordKind.DIMINISHED_7)
    JellyTubeTheme {
        ChordDetailView(sample = sample, style = null, pressed = sample.chords.first(), isSounding = false, onClickPlay = {})
    }
}

@Preview
@Composable
private fun ChordDetailViewConnectedPreview() {
    val sample = ChordSample.Connected(ChordConnection.NEO_RIEMANNIAN)
    JellyTubeTheme {
        ChordDetailView(sample = sample, style = null, pressed = sample.chords[1], isSounding = true, onClickPlay = {})
    }
}
