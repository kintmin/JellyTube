package com.kintmin.presentation.ui.chord_studio.tune

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.SkeletonNote
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.presentation.ui.chord_studio.animateScrollToShow

private val START_PADDING = 12.dp
private val BAR_GAP = 4.dp

/** 가장 짧은 마디도 손가락으로 누를 수 있어야 한다. */
private val MIN_BAR_WIDTH = 56.dp

/** 멜로디를 마디마다 나눠 그리고, 뼈대 음의 높이에 가로줄을 긋는다. [chordsOf] 와 [descriptionOf] 는 마디마다 붙일 말이다. */
@Composable
internal fun TuneScoreView(
    sung: SungTune,
    selectedBar: Int,
    soundingBar: Int?,
    chordsOf: (bar: Int) -> String,
    descriptionOf: (bar: Int) -> String,
    onSelect: (bar: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bars = sung.skeleton
    // 옮길 수 있는 데까지 미리 잡아 두어야 뼈대 음을 옮겨도 나머지 음의 높이가 그대로 보인다.
    val keys = remember(sung) {
        minOf(bars.minOf { it.choices.first() } - 3, sung.notes.minOf { it.midi })..
            maxOf(bars.maxOf { it.choices.last() }, sung.notes.maxOf { it.midi })
    }
    val listState = rememberLazyListState()
    LaunchedEffect(soundingBar) { soundingBar?.let { listState.animateScrollToShow(it) } }
    BoxWithConstraints(modifier = modifier) {
        val width = maxWidth - START_PADDING - screenHorizontalMargin - BAR_GAP * bars.lastIndex
        val widthPerTick = width / bars.last().endTick
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(start = START_PADDING, end = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(BAR_GAP),
        ) {
            itemsIndexed(bars) { index, bar ->
                TuneBarCell(
                    modifier = Modifier.width(maxOf(widthPerTick * (bar.endTick - bar.startTick), MIN_BAR_WIDTH)),
                    bar = bar,
                    notes = sung.notes.filter { it.startTick in bar.startTick until bar.endTick },
                    keys = keys,
                    chords = chordsOf(index),
                    description = descriptionOf(index),
                    isSelected = index == selectedBar,
                    isSounding = index == soundingBar,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun TuneBarCell(
    bar: SkeletonNote,
    notes: List<MelodyNote>,
    keys: IntRange,
    chords: String,
    description: String,
    isSelected: Boolean,
    isSounding: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val shape = MaterialTheme.shapes.small
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.subtleFill)
            .border(BorderStroke(2.dp, if (isSelected) colors.accentContent else Color.Transparent), shape)
            .selectable(selected = isSelected, onClick = onClick)
            .semantics {
                contentDescription = description
                if (isSounding) stateDescription = "재생 중"
                onClick(label = "골라서 듣기", action = null)
            },
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).clearAndSetSemantics {},
            text = chords,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSounding) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val noteColor = if (isSounding) colors.accentLight else colors.accentMid
        val lineColor = colors.contentSubtle
        val soundingColor = MaterialTheme.colorScheme.tertiary
        Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
            fun xOf(tick: Int) = size.width * (tick - bar.startTick) / (bar.endTick - bar.startTick)
            fun yOf(midi: Int) = size.height * (keys.last - midi + 0.5f) / (keys.last - keys.first + 1)
            drawLine(lineColor, Offset(0f, yOf(bar.midi)), Offset(size.width, yOf(bar.midi)), strokeWidth = 1.dp.toPx())
            val thickness = 6.dp.toPx()
            for (note in notes) {
                val left = xOf(note.startTick)
                // 같은 음이 이어져도 둘로 보이게 끝을 조금 남긴다.
                val width = (xOf(note.endTick) - left - 1.dp.toPx()).coerceAtLeast(2.dp.toPx())
                drawRoundRect(noteColor, Offset(left, yOf(note.midi) - thickness / 2), Size(width, thickness), CornerRadius(thickness / 2))
            }
            if (isSounding) {
                val height = 3.dp.toPx()
                drawRect(soundingColor, Offset(0f, size.height - height), Size(size.width, height))
            }
        }
    }
}

@Preview
@Composable
private fun TuneScoreViewPreview() {
    val chords = ChordGenre.POP.example
    val tune = recommendTunes(chords, placement = null, feeling = null, count = 1).first()
    JellyTubeTheme {
        TuneScoreView(
            sung = checkNotNull(singTune(chords.copy(tune = tune), placement = null)),
            selectedBar = 1,
            soundingBar = 2,
            chordsOf = { "C" },
            descriptionOf = { "${it + 1}마디, C, 뼈대 음 도" },
            onSelect = {},
        )
    }
}

@Preview
@Composable
private fun TuneBarCellPreview() {
    val beat = MelodyNote.TICKS_PER_BEAT
    JellyTubeTheme {
        TuneBarCell(
            modifier = Modifier.width(80.dp),
            bar = SkeletonNote(startTick = 0, endTick = 4 * beat, midi = 72, choices = listOf(67, 72, 76, 79), chordIndices = listOf(0)),
            notes = listOf(MelodyNote(0, 2 * beat, 72), MelodyNote(2 * beat, beat, 76), MelodyNote(3 * beat, beat, 74)),
            keys = 64..88,
            chords = "C",
            description = "1마디, C, 뼈대 음 도",
            isSelected = true,
            isSounding = false,
            onClick = {},
        )
    }
}
