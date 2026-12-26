package com.kintmin.presentation.ui.chord_studio.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEvidence
import com.kintmin.domain.chord_studio.model.ChordImpression
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordMove
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.chord_studio.text.degree
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

@Composable
internal fun ChordFactsView(chord: Chord, modifier: Modifier = Modifier, previous: Chord? = null) {
    val kind = chord.kind
    val sharedNotes = chord.notes.filter { it.pitchClass in previous?.pitchClasses.orEmpty() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NotesFact(chord = chord, label = "쌓는 방식", value = kind.stack.title)
        if (sharedNotes.isNotEmpty()) {
            ChordFact(label = "앞 화음과 같은 음", value = sharedNotes.joinToString { it.label })
        }
        TritoneFact(kind)
        FeelingFact(kind.impression)
        kind.styles.forEach { (style, evidence) ->
            ChordFact(label = style.label, value = kind.styleReasons.getValue(style), evidence = evidence)
        }
        EvidenceFact(kind.styles.values + kind.impression.evidence)
    }
}

/** 앞 화음에서 이름 붙은 길로 넘어온 것을 설명한다. */
@Composable
internal fun ChordMoveFactsView(link: LinkedChord, modifier: Modifier = Modifier) {
    val kind = link.chord.kind
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NotesFact(chord = link.chord, label = "화음의 종류", value = kind.text.term)
        TritoneFact(kind)
        FeelingFact(link.impression)
        link.styles.entries.groupBy({ it.value }, { it.key }).forEach { (evidence, styles) ->
            ChordFact(label = "즐겨 쓴 시대와 장르", value = styles.joinToString { it.label }, evidence = evidence)
        }
        EvidenceFact(link.styles.values + link.impression.evidence)
    }
}

@Composable
private fun NotesFact(chord: Chord, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ChordFact(modifier = Modifier.weight(1f), label = "구성음", value = chord.notes.joinToString { it.label })
        ChordFact(modifier = Modifier.weight(1f), label = label, value = value)
    }
    if (chord.isSlash) {
        ChordFact(
            label = "베이스",
            value = "${chord.bass.label}. 근음 대신 ${chord.bassInterval.degree}를 맨 아래에 둔 분수 화음입니다.",
        )
    }
}

@Composable
private fun TritoneFact(kind: ChordKind) {
    if (kind.tritoneCount == 0) return
    ChordFact(
        label = "트라이톤 ${kind.tritoneCount}개",
        value = "정확히 반 옥타브 떨어진 두 음입니다. 어딘가로 옮겨 가고 싶은 긴장을 만듭니다.",
    )
}

@Composable
private fun FeelingFact(impression: ChordImpression) {
    ChordFact(label = "느낌", value = impression.feelings.joinToString { it.label }, evidence = impression.evidence)
}

@Composable
internal fun EvidenceFact(evidences: List<ChordEvidence>) {
    ChordFact(
        label = "근거",
        value = evidences.distinct().sorted().joinToString("\n") { "${it.label}: ${it.description}" },
    )
}

@Composable
internal fun ChordFact(label: String, value: String, modifier: Modifier = Modifier, evidence: ChordEvidence? = null) {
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
private fun ChordFactsViewPreview() {
    JellyTubeTheme {
        ChordFactsView(chord = Chord(PitchName(PitchLetter.C), ChordKind.DIMINISHED_7))
    }
}

@Preview
@Composable
private fun ChordMoveFactsViewPreview() {
    JellyTubeTheme {
        ChordMoveFactsView(
            link = LinkedChord(Chord(PitchName(PitchLetter.G), ChordKind.DOMINANT_7), ChordMove.HOME_DOMINANT),
        )
    }
}
