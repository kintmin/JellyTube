package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.beatsOf
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.component.core.ExpandToggleRow
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.BassMotion
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.link.SelectedChordView
import com.kintmin.presentation.ui.chord_studio.text.degree
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text

@Composable
internal fun LinkOptionsView(
    progression: ChordProgression,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedLink = data.selectedLink
    val isDirect = data.choosingWay == ChoosingWay.DIRECT
    Column(modifier = modifier) {
        if (selectedLink != null) {
            SelectedChordView(
                progression = progression,
                index = selectedLink,
                beats = remember(data.varied, data.placement, selectedLink) { data.varied?.beatsOf(selectedLink, data.placement) },
                sendIntent = sendIntent,
            )
            // 직접 고를 때는 근음, 종류와 함께 고른다.
            if (!isDirect) {
                ChordBassRow(
                    chord = progression.chords[selectedLink],
                    // 짚던 음을 다시 누른 것이면 다시 들려주기만 한다.
                    onSelect = { interval ->
                        sendIntent(
                            if (interval == progression.chords[selectedLink].bassInterval) {
                                ChordStudioIntent.OnSelectLink(selectedLink)
                            } else {
                                ChordStudioIntent.OnSelectBass(interval)
                            },
                        )
                    },
                )
            }
        } else {
            if (data.isSongOptionsFolded) {
                OptionDescription("마음에 들면 저장하거나 곡으로 펼쳐 보세요. 화음을 누르면 하나씩 바꿀 수 있습니다.")
            }
            // 멜로디에서 찾은 화음은 테마의 흐름을 따르지 않는다.
            data.theme?.takeIf { data.canAddTune }?.let { theme ->
                DescribedOptionRow(
                    title = "흐름",
                    options = theme.flows,
                    selected = data.flow,
                    labelOf = { it.text.name },
                    description = data.flow?.text?.description
                        ?: "지금 화음은 테마의 흐름과 다릅니다. 하나를 고르면 그 흐름의 화음으로 바뀝니다.",
                    onSelect = { sendIntent(ChordStudioIntent.OnSelectFlow(it)) },
                )
            }
        }
        if (data.canFoldSongOptions) {
            ExpandToggleRow(
                isExpanded = !data.isSongOptionsFolded,
                expandText = "더 잇거나 바꾸기",
                onClick = { sendIntent(ChordStudioIntent.OnToggleSongOptions) },
            )
        }
        if (data.isSongOptionsFolded) return@Column
        ChoosingWayRow(
            ways = data.choosingWays,
            selected = data.choosingWay,
            onSelect = { sendIntent(ChordStudioIntent.OnSelectChoosingWay(it)) },
        )
        if (!isDirect) {
            FeelingOptions(
                selected = data.feeling,
                countOf = { feeling -> if (data.choosingWay == ChoosingWay.CHORD) data.chordCount(feeling) else null },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectFeeling(it)) },
            )
        }
        if (data.choosingWay != ChoosingWay.PHRASE && data.canChooseDirection) {
            DirectionRow(selected = data.direction, onSelect = { sendIntent(ChordStudioIntent.OnSelectDirection(it)) })
        }
        if (isDirect) return@Column
        // 만들던 곡의 앞 화음에 이은 것은 통째로 옮기면 거기서 이어지지 않는다.
        if (selectedLink == null && progression.preceding.isEmpty()) {
            PreselectedOptionRow(
                title = "시작음",
                options = PitchName.COMMON,
                selected = PitchName.COMMON.first { it.pitchClass == progression.chords.first().root.pitchClass },
                // 같은 건반도 화음에 따라 A♭ 이나 G♯ 으로 부르므로, 옮긴 첫 화음의 이름을 따라야 둘이 어긋나지 않는다.
                labelOf = { progression.take(1).startingOn(it).chords.first().root.symbol },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectStart(it)) },
            )
        }
        if (selectedLink == null && data.canSmoothBass) {
            PreselectedOptionRow(
                title = "베이스",
                options = BassMotion.entries,
                selected = data.bassMotion,
                labelOf = { it.label },
                onSelect = { sendIntent(ChordStudioIntent.OnSelectBassMotion(it)) },
            )
        }
    }
}

/** 근음만 짚을 수 있는 화음에는 없다. */
@Composable
private fun ChordBassRow(chord: Chord, onSelect: (Interval) -> Unit) {
    val intervals = chord.kind.bassIntervals
    if (intervals.size == 1) return
    DescribedOptionRow(
        title = "베이스",
        options = intervals,
        selected = chord.bassInterval,
        labelOf = { (chord.root + it).symbol },
        description = if (chord.isSlash) {
            "${chord.label}. 베이스가 근음 대신 ${chord.bassInterval.degree}를 짚는 분수 화음입니다."
        } else {
            "베이스가 근음을 짚습니다. 다른 음을 고르면 앞뒤 베이스와 한 걸음씩 이을 수 있습니다."
        },
        onSelect = onSelect,
    )
}

@Preview
@Composable
private fun ChordBassRowPreview() {
    val chord = Chord(PitchName.COMMON.first(), ChordKind.MAJOR_7, bassInterval = Interval.MAJOR_THIRD)
    JellyTubeTheme { Column { ChordBassRow(chord = chord, onSelect = {}) } }
}

@Preview
@Composable
private fun LinkOptionsViewSelectedPreview() {
    val theme = SongTheme.RAINY_WINDOW
    val progression = ChordStudioUiState().songOf(theme).progression
    JellyTubeTheme {
        LinkOptionsView(
            progression = progression,
            data = ChordStudioUiState(stage = Stage.LINKING, theme = theme, progression = progression, selectedLink = 2),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun LinkOptionsViewPreview() {
    val progression = ChordProgression(ChordKind.MINOR)
    JellyTubeTheme {
        LinkOptionsView(progression = progression, data = ChordStudioUiState(progression = progression), sendIntent = {})
    }
}

@Preview
@Composable
private fun LinkOptionsViewThemePreview() {
    val theme = SongTheme.RAINY_WINDOW
    val progression = ChordStudioUiState().songOf(theme).progression
    JellyTubeTheme {
        LinkOptionsView(
            progression = progression,
            data = ChordStudioUiState(theme = theme, progression = progression),
            sendIntent = {},
        )
    }
}
