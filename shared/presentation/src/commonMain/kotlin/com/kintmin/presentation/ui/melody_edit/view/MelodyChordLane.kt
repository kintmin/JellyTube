package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.soundingChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.chord_studio.text.label
import kotlin.math.roundToInt

internal val CHORD_LANE_HEIGHT = 48.dp

/** 좌우 여백에 한 글자를 더한 너비. 이보다 좁은 칸에 이름을 쓰면 옆 칸까지 넘친다. */
private val MIN_NAME_WIDTH = 28.dp

/** 곡에 붙인 화음을 시간축에 늘어놓는다. 누르면 그 화음을 바꾸러 간다. */
@Composable
internal fun MelodyChordLane(
    score: MelodyScore,
    viewport: TimelineViewportState,
    positionMs: State<Long>,
    onClickChord: (MelodyChordCell) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val cellColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val cells = remember(score.chordSections) { score.chordCells() }
    val names = remember(score.chordSections) { score.chordSections.map { it.chordNames() } }
    val currentCells by rememberUpdatedState(cells)
    val currentScore by rememberUpdatedState(score)
    val currentOnClickChord by rememberUpdatedState(onClickChord)
    Layout(
        modifier = modifier
            .clipToBounds()
            .drawWithContent {
                drawGridLines(viewport, score, score.ticksPerBar, colors)
                cells.forEach { cell ->
                    val left = viewport.xOf(score.msOf(cell.startTick)) + 1.dp.toPx()
                    val right = viewport.xOf(score.msOf(cell.endTick)) - 1.dp.toPx()
                    val cellSize = Size((right - left).coerceAtLeast(1f), size.height - 8.dp.toPx())
                    drawRoundRect(cellColor, Offset(left, 4.dp.toPx()), cellSize, CornerRadius(8.dp.toPx()))
                }
                drawContent()
                drawPlayhead(viewport, positionMs.value, colors)
            }
            .pointerInput(viewport) {
                tapOrPan(
                    viewport = viewport,
                    onPanY = {},
                    onTap = { position ->
                        val tick = currentScore.tickAt(viewport.msAt(position.x))
                        currentCells.find { tick in it.startTick until it.endTick }?.let(currentOnClickChord)
                    },
                )
            },
        content = {
            cells.forEach { cell ->
                val chord = names[cell.sectionIndex][cell.link]
                Text(
                    modifier = Modifier
                        .semantics {
                            role = Role.Button
                            contentDescription = "${cell.startTick / score.ticksPerBar + 1}마디 화음 $chord"
                            // 누르는 것은 줄 전체가 받는다. 여기서 받으면 화음 위에서 끌어 화면을 옮길 수 없다.
                            onClick(label = "바꾸기") { onClickChord(cell); true }
                        }
                        .drawWithContent { if (size.width >= MIN_NAME_WIDTH.toPx()) drawContent() }
                        .padding(horizontal = 8.dp)
                        .wrapContentHeight(),
                    text = chord,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) { measurables, constraints ->
        val placed = measurables.mapIndexedNotNull { index, measurable ->
            // 앞이 화면 밖으로 나간 화음도 이름은 보이게 한다.
            val left = viewport.xOf(score.msOf(cells[index].startTick)).coerceAtLeast(0f).roundToInt()
            val right = viewport.xOf(score.msOf(cells[index].endTick)).coerceAtMost(constraints.maxWidth.toFloat()).roundToInt()
            if (left >= right) null else measurable.measure(Constraints.fixed(right - left, constraints.maxHeight)) to left
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placed.forEach { (placeable, left) -> placeable.place(left, 0) }
        }
    }
}

/** 변주가 바꿔 놓은 화음은 들리는 이름을 먼저 적는다. */
private fun ChordSection.chordNames(): List<String> = soundingChords().zip(song.progression.chords) { sounding, chord ->
    if (sounding == chord) chord.label else "${sounding?.label ?: "바뀐 화음"}, 원래 ${chord.label}"
}

@Preview
@Composable
private fun MelodyChordLanePreview() {
    JellyTubeTheme {
        val chords = ChordSample.Linked(SongTheme.RAINY_WINDOW.flows.first().progression)
        val score = performChords(chords, ChordPattern.BLOCK, MelodyInstrument.LEAD).score
        MelodyChordLane(
            modifier = Modifier.fillMaxWidth().height(CHORD_LANE_HEIGHT),
            score = score,
            viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
                .apply { updateContent(score.endMs); updateWidth(800f) },
            positionMs = remember { mutableLongStateOf(1_200) },
            onClickChord = {},
        )
    }
}
