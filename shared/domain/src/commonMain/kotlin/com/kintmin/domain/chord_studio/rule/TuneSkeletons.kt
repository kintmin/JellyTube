package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.random.Random

/** 가락이 오르내리는 가운데 높이. */
private const val TUNE_CENTER = 70
private const val HIGHEST_SKELETON_KEY = 83
private const val DRAFT_COUNT = 30

/** 이보다 짧은 가락은 맺는 음까지 갈 자리가 모자라, 굴곡을 바꿔도 뼈대가 거의 같다. */
const val MIN_BARS_IN_CONTOUR = 3

/** 여덟 마디 동안 뼈대가 [TUNE_CENTER] 에서 몇 반음 위로 가는가. */
private val TuneContour.heights: List<Int>
    get() = when (this) {
        TuneContour.ARCH -> listOf(0, 4, 7, 2, 2, 8, 12, 0)
        TuneContour.FALL -> listOf(9, 7, 4, 2, 7, 4, 2, 0)
        TuneContour.RISE -> listOf(-5, -3, 1, 4, -1, 4, 8, 12)
        TuneContour.WAVE -> listOf(0, 7, -2, 4, 0, 8, -3, 0)
        TuneContour.STAY -> listOf(0, 0, 2, -1, 0, 0, 9, 0)
    }

/**
 * 네 마디까지는 앞 절반만 쓰고, 그보다 길면 여덟 마디의 모양을 길이에 맞춘다. 물결과 머무름은 줄이면 모양이 뭉개져 맺기 앞을
 * 덜어 낸다.
 */
private fun TuneContour.heightsFor(barCount: Int): List<Int> = (0 until barCount).chunked(8).flatMap { bars ->
    when {
        this != TuneContour.WAVE && this != TuneContour.STAY -> heights.take(if (bars.size > 4) 8 else 4).spreadTo(bars.size)
        bars.size > 4 -> heights.take(bars.size - 2) + heights.takeLast(2)
        else -> heights.take(bars.size)
    }
}

/** 굴곡이 오르거나 내리는 자리에서 [move] 가 거스르거나, 머무는 자리에서 뛴다. */
private fun isAgainst(contourMove: Double, move: Int): Boolean = when {
    contourMove > 2 -> move <= 0
    contourMove < -2 -> move >= 0
    else -> abs(move) > 3
}

/**
 * 마디마다 딛을 화음음. [contour] 를 따라 한 걸음씩 잇고 가장 높은 음은 한 번만 나오는 것을, [seed] 로 흔들어 여러 벌 그려 보고
 * 고른다. [kept] 는 이미 고른 앞부분이라 화음에 없는 음만 옮긴다. [after] 는 앞서 부른 가락의 끝 음이다.
 */
internal fun VoicedProgression.skeletonOf(
    bars: List<TuneBar>,
    contour: TuneContour,
    form: TuneForm,
    kept: List<Int> = emptyList(),
    after: Int? = null,
    seed: Int = 0,
): List<Int> {
    val fixed = bars.zip(kept) { bar, key -> bar.choices[bar.choices.indexOfNearest(key)] }
    if (fixed.size == bars.size) return fixed

    val parts = form.partsFor(bars.size)
    val heights = contour.heightsFor(bars.size).map { TUNE_CENTER + it }
    // 앞 가락이 끝난 높이에서 시작해 네 마디에 걸쳐 제 높이로 돌아온다.
    val lift = if (after == null) 0.0 else (after - heights.first()).toDouble()
    val goals = heights.mapIndexed { index, height -> height + lift * (4 - index).coerceAtLeast(0) / 4 }
    val options = bars.mapIndexed { index, bar ->
        fixed.getOrNull(index)?.let(::listOf) ?: if (index == bars.lastIndex) closingKeysOf(bar) else bar.draftKeys
    }

    fun costOf(index: Int, before: Int?, key: Int, goals: List<Double>): Double {
        val chord = bars[index].chord
        val isOpenEnded = parts[index] == TunePart.HALF_CLOSE && key.isSameNoteAs(tonic)
        val moveCost = before?.let {
            stepCost(it, key) +
                (if (isAgainst(goals[index] - goals[index - 1], key - it)) 2.0 else 0.0) +
                (if (isParallelOctave(bars[index - 1].chord, it, chord, key)) 3.0 else 0.0)
        }
        return 0.28 * abs(key - goals[index]) +
            (if (index == bars.lastIndex) chord.closingCost(key) else chord.toneCost(key)) +
            (if (isOpenEnded) 1.4 else 0.0) +
            (moveCost ?: 0.0)
    }

    /** 같은 생각으로 돌아온 마디는 화음까지 같으면 뼈대도 같게 둔다. */
    fun List<Int>.repeatingIdeas(): List<Int> = mapIndexed { index, key ->
        val first = parts.indexOf(parts[index])
        val isIdeaAgain = form != TuneForm.SENTENCE && parts[index] < TunePart.CONTRAST && first < index && index >= fixed.size
        if (isIdeaAgain && bars[first].chord.tones == bars[index].chord.tones) this[first] else key
    }

    val random = Random(seed)
    fun draft(looseness: Double): List<Int> {
        val bentGoals = goals.map { it + (random.nextDouble() - 0.5) * 3 * looseness }
        val whims = options.map { keys -> keys.associateWith { random.nextDouble() * looseness } }
        return cheapestPath(options) { index, path, key ->
            costOf(index, path?.key, key, bentGoals) + whims[index].getValue(key)
        }.repeatingIdeas()
    }

    return List(DRAFT_COUNT) { draft(looseness = if (it == 0) 0.2 else 1.3) }.minBy { line ->
        line.indices.sumOf { costOf(it, line.getOrNull(it - 1), line[it], goals) } + line.flaws()
    }
}

/** 한 걸음씩 볼 때는 알 수 없는 흠. 좁거나 너무 넓은 것, 가장 높은 음이 여러 번인 것, 몇 음만 맴도는 것, 셋이 잇달아 같은 것이다. */
private fun List<Int>.flaws(): Double {
    val width = max() - min()
    return 0.8 * ((if (size > 4) 9 else size + 2) - width).coerceAtLeast(0) + 1.5 * (width - 16).coerceAtLeast(0) +
        1.6 * (count { it == max() } - 1) +
        1.5 * ((size - 1).coerceAtMost(5) - distinct().size).coerceAtLeast(0) +
        3.0 * windowed(3).count { it.distinct().size == 1 }
}

private val TuneBar.draftKeys: List<Int> get() = choices.filter { it <= HIGHEST_SKELETON_KEY }

/** 으뜸음에서 맺는다. 화음에 으뜸음이 없거나 다른 음과 부딪치면, 부딪치지 않는 화음음 가운데서 고른다. */
private fun VoicedProgression.closingKeysOf(bar: TuneBar): List<Int> {
    val restful = bar.draftKeys.filterNot { bar.chord.rubs(it) }.ifEmpty { bar.draftKeys }
    return restful.filter { it.isSameNoteAs(tonic) }.ifEmpty { restful }
}

/** 화음에 [key] 의 바로 반음 아래 음이 있다. 가락이 거기 머물면 부딪쳐 들린다. */
internal fun ChordVoices.rubs(key: Int): Boolean = (key - 1) % SEMITONES_PER_OCTAVE in tones

/** 3도가 화음의 색을 가장 또렷이 들려주고, 근음은 거기서 끝난 것처럼 들려 다음 마디로 이어지지 않는다. */
private fun ChordVoices.toneCost(key: Int): Double = (if (rubs(key)) 1.0 else 0.0) + when ((key - bass).mod(SEMITONES_PER_OCTAVE)) {
    0 -> 0.8
    3, 4 -> 0.0
    7 -> 0.3
    else -> 0.15
}

private fun ChordVoices.closingCost(key: Int): Double = when ((key - bass).mod(SEMITONES_PER_OCTAVE)) {
    0 -> -1.2
    3, 4 -> -0.6
    7 -> -0.2
    else -> 0.6
}

private fun stepCost(from: Int, to: Int): Double = when (abs(to - from)) {
    0 -> 0.3
    1, 2 -> 0.0
    3, 4 -> 0.4
    5, 7 -> 0.6
    6 -> 2.0
    8, 9 -> 1.4
    in 10..12 -> 2.2
    else -> 9.0
}

/** 가락과 베이스가 옥타브로 나란히 움직이면 두 성부가 하나로 들린다. */
private fun isParallelOctave(before: ChordVoices, from: Int, now: ChordVoices, to: Int): Boolean =
    from != to && from.isSameNoteAs(before.bass) && to.isSameNoteAs(now.bass)
