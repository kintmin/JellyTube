package com.kintmin.presentation.ui.chord_studio.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.ChartLabelStyle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.pitchesIn
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.presentation.ui.chord_studio.pianoBlackKey
import com.kintmin.presentation.ui.chord_studio.pianoPressedKey
import com.kintmin.presentation.ui.chord_studio.pianoWhiteKey
import com.kintmin.presentation.ui.chord_studio.text.label

private val KEYS_HEIGHT = 104.dp
private const val BLACK_KEY_WIDTH_RATIO = 0.6f
private const val BLACK_KEY_HEIGHT_RATIO = 0.62f

/** 한 옥타브만 그리면 건반이 뭉툭해 피아노로 보이지 않는다. */
private const val MIN_OCTAVES = 2

/** 더 키우면 이웃한 검은건반의 이름이 서로 밀려 제 건반을 벗어난다. */
private const val MAX_LABEL_FONT_SCALE = 1.3f

private val WHITE_KEY_CLASSES = PitchLetter.entries.map { it.semitones }.toSet()
private val Int.isWhiteKey: Boolean get() = mod(Pitch.SEMITONES_PER_OCTAVE) in WHITE_KEY_CLASSES

/** 검은건반 묶음이 시작하는 흰건반. 여기서 끊지 않으면 묶음이 잘려 어느 음인지 읽히지 않는다. */
private val KEY_GROUP_STARTS = setOf(PitchLetter.C.semitones, PitchLetter.F.semitones)
private val Int.isKeyGroupStart: Boolean get() = mod(Pitch.SEMITONES_PER_OCTAVE) in KEY_GROUP_STARTS

/**
 * [pressed] 를 누른 건반. [chords] 가 모두 들어가는 폭으로 그려 화음이 바뀌어도 건반이 움직이지 않는다.
 * 검은건반의 이름은 위에, 흰건반의 이름은 아래에 적는다. 이웃한 반음은 한 줄에 적으면 겹친다.
 */
@Composable
internal fun PianoKeyboardView(
    chords: List<List<Pitch>>,
    pressed: List<Pitch>,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = ChartLabelStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    val density = LocalDensity.current
    val labelDensity = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE))
    val labels = pressed.map { it.midi to textMeasurer.measure(it.label, labelStyle, density = labelDensity) }
    val labelHeight = with(density) { labels.maxOf { it.second.size.height }.toDp() }
    val description = "누르는 건반 " + pressed.joinToString { it.label }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(KEYS_HEIGHT + labelHeight * 2)
            .semantics { contentDescription = description },
    ) {
        val keys = KeyLayout(range = keyRangeOf(chords), width = size.width)
        val top = labelHeight.toPx()
        val height = KEYS_HEIGHT.toPx()
        drawKeys(keys, pressed = pressed.map { it.midi }.toSet(), top = top, height = height)
        labels.groupBy { (midi, _) -> midi.isWhiteKey }.forEach { (isWhiteKey, row) ->
            val lefts = spreadOut(row.map { (midi, label) -> keys.centerOf(midi) to label.size.width.toFloat() })
            row.zip(lefts) { (_, label), left ->
                drawText(
                    textLayoutResult = label,
                    topLeft = Offset(x = left.coerceIn(0f, size.width - label.size.width), y = if (isWhiteKey) top + height else 0f),
                )
            }
        }
    }
}

private fun keyRangeOf(chords: List<List<Pitch>>): IntRange {
    val midis = chords.flatten().map { it.midi }
    val first = (midis.min() downTo 0).first { it.isKeyGroupStart }
    val shortest = first + MIN_OCTAVES * Pitch.SEMITONES_PER_OCTAVE
    val end = generateSequence(maxOf(midis.max() + 1, shortest)) { it + 1 }.first { it.isKeyGroupStart }
    return first until end
}

/** 가운데와 폭으로 받은 이름들의 왼쪽 끝. 저마다 가운데에 두고, 겹치는 이웃은 양쪽으로 똑같이 밀어낸다. */
private fun spreadOut(names: List<Pair<Float, Float>>): List<Float> {
    val pushedRight = names.map { (center, width) -> center - width / 2 }.toMutableList()
    val pushedLeft = pushedRight.toMutableList()
    for (i in 1..names.lastIndex) pushedRight[i] = maxOf(pushedRight[i], pushedRight[i - 1] + names[i - 1].second)
    for (i in names.lastIndex - 1 downTo 0) pushedLeft[i] = minOf(pushedLeft[i], pushedLeft[i + 1] - names[i].second)
    return pushedRight.zip(pushedLeft) { right, left -> (right + left) / 2 }
}

private class KeyLayout(private val range: IntRange, width: Float) {

    val whites = range.filter { it.isWhiteKey }
    val blacks = range.filterNot { it.isWhiteKey }
    val whiteWidth = width / whites.size

    fun centerOf(midi: Int): Float {
        val whitesBelow = whites.count { it < midi }
        return (if (midi.isWhiteKey) whitesBelow + 0.5f else whitesBelow.toFloat()) * whiteWidth
    }
}

private fun DrawScope.drawKeys(keys: KeyLayout, pressed: Set<Int>, top: Float, height: Float) {
    val gap = 1.dp.toPx()
    keys.whites.forEach { midi ->
        drawRect(
            color = if (midi in pressed) pianoPressedKey else pianoWhiteKey,
            topLeft = Offset(keys.centerOf(midi) - keys.whiteWidth / 2 + gap / 2, top),
            size = Size(keys.whiteWidth - gap, height),
        )
    }
    val blackSize = Size(keys.whiteWidth * BLACK_KEY_WIDTH_RATIO, height * BLACK_KEY_HEIGHT_RATIO)
    val border = 2.dp.toPx()
    keys.blacks.forEach { midi ->
        val left = keys.centerOf(midi) - blackSize.width / 2
        drawRect(color = pianoBlackKey, topLeft = Offset(left, top), size = blackSize)
        // 테두리를 남기지 않으면 양옆의 눌린 흰건반과 한 덩어리로 보인다.
        if (midi in pressed) {
            drawRect(
                color = pianoPressedKey,
                topLeft = Offset(left + border, top),
                size = Size(blackSize.width - border * 2, blackSize.height - border),
            )
        }
    }
}

@Preview
@Composable
private fun PianoKeyboardViewPreview() {
    val chords = ChordSample.Single(ChordKind.EIGHT_NOTE_CLUSTER).pitchesIn(placement = null)
    JellyTubeTheme {
        PianoKeyboardView(chords = chords, pressed = chords.first())
    }
}
