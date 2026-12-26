package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.math.roundToInt

/** 가락의 뼈대가 앉는 가장 낮은 건반. 가락을 얹은 화음은 이 아래에 놓는다. */
internal const val TUNE_BOTTOM = 67
internal const val TUNE_TOP = 88

/** 가락의 한 마디. 악보의 마디 선이 아니라 화음이 바뀌는 자리에서 시작하고, [figures] 박으로 적은 리듬 가운데 하나로 부른다. */
internal class TuneBar(val startTick: Int, val endTick: Int, private val cues: List<VoicedCue>, figures: List<Int>) {

    val stepCount: Int = (endTick - startTick) / SIXTEENTH

    /** 여덟의 7박처럼 꼭 맞는 리듬이 없는 마디는 가까운 쪽으로, 한가운데면 긴 쪽으로 부른다. */
    val figureBeats: Int = figures.sortedDescending().minBy { abs(stepCount - it * STEPS_IN_BEAT) }
    private val secondStrongStep: Int = STEPS_IN_BEAT * if (figureBeats == 4) 2 else 3

    /** 마디가 시작할 때의 화음. */
    val chord: ChordVoices = chordAt(startTick)

    /** 곡의 처음으로 돌아가는 화음이 이 마디에서 시작하는가. */
    val isReturn: Boolean = cues.any { it.startTick in startTick until endTick && it.chord.source.isReturn }

    /** 뼈대를 놓을 수 있는 건반. */
    val choices: List<Int> = (TUNE_BOTTOM..TUNE_TOP).filter { it % SEMITONES_PER_OCTAVE in chord.tones }

    /** 마디 안에서 울리는 화음. */
    val chords: List<ChordVoices>
        get() = listOf(chord) + cues.filter { it.startTick > startTick && it.startTick < endTick }.map { it.chord }

    fun chordAt(tick: Int): ChordVoices = (cues.lastOrNull { it.startTick <= tick } ?: cues.first()).chord

    fun isStrong(step: Int): Boolean = step == 0 || (figureBeats > 3 && step == secondStrongStep)
}

/** 한 박의 16분음표 칸 수. */
internal const val STEPS_IN_BEAT = 4

/** 한 화음이 [bar] 보다 길면 고르게 나누고, 짧으면 한 마디가 찰 때까지 모은다. 반 마디가 안 되게 남는 끝은 앞 마디에 붙인다. */
internal fun Phrase.tuneBars(bar: Int): List<TuneBar> {
    val starts = chords.map { it.startTick }.fold(emptyList<Int>()) { starts, start ->
        val isNext = starts.isEmpty() || (start - starts.last() >= bar && endTick - start >= bar / 2)
        if (isNext) starts + start else starts
    }
    return (starts + endTick).zipWithNext().flatMap { (start, end) ->
        val count = ((end - start) / bar.toDouble()).roundToInt().coerceAtLeast(1)
        val figures = if (bar == 5 * BEAT) listOf(3, 4, 5) else listOf(3, 4)
        List(count + 1) { start + (end - start) * it / count }.zipWithNext { from, until -> TuneBar(from, until, chords, figures) }
    }
}

internal fun List<Int>.indexOfNearest(key: Int): Int = indices.minBy { abs(this[it] - key) }

/** 자리마다 하나씩 골라 온 길. [key] 는 고른 건반이나 화음의 번호고, [cost] 는 여기까지의 비용이다. */
internal class KeyPath(val key: Int, val cost: Double, val previous: KeyPath?)

/** 자리마다 [options] 에서 하나씩 골라 비용이 가장 작은 길. [costOf] 는 앞 길에 하나를 더 잇는 비용이고, 첫 자리에는 앞 길이 없다. */
internal fun cheapestPath(options: List<List<Int>>, costOf: (index: Int, path: KeyPath?, key: Int) -> Double): List<Int> {
    val paths = options.foldIndexed(emptyList<KeyPath>()) { index, paths, keys ->
        keys.map { key ->
            paths.ifEmpty { listOf(null) }
                .map { path -> KeyPath(key, cost = (path?.cost ?: 0.0) + costOf(index, path, key), previous = path) }
                .minBy { it.cost }
        }
    }
    return generateSequence(paths.minBy { it.cost }) { it.previous }.map { it.key }.toList().asReversed()
}
