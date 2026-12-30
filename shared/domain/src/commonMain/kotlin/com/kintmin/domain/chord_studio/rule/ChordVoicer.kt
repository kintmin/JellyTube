package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import com.kintmin.musictheory.isMuddy
import kotlin.math.abs

internal val BASS_KEYS = 36..52
private val INNER_KEYS = 47..76
private val TOP_KEYS = 63..83

/** 거듭 높이거나 낮춰도 갈 데가 남게, 높낮이를 고른 화음은 더 넓게 쓴다. */
private val DIRECTED_TOP_KEYS = 57..90

/** 맨 윗소리가 화음마다 향하는 건반. 오르내림이 있어야 이은 화음이 가락으로 들린다. */
private val TOP_LINE = listOf(70, 74, 77, 72, 72, 78, 82, 70)

/** 맨 윗소리가 [slot] 번째 칸에서 향하는 건반. */
internal fun topGoalAt(slot: Int): Int = TOP_LINE[slot % TOP_LINE.size]

/** 맨 윗소리와 속소리 사이에 비워 두는 반음 수. 더 붙으면 맨 윗소리가 가락으로 따로 들리지 않는다. */
internal const val TOP_GAP = 3

private const val PERFECT_FIFTH = 7

/** 놓을 화음과 그 칸. */
internal class ChordInSlot(val slot: Int, val chord: Chord, val direction: SoundDirection? = null)

/** 화음 하나를 놓은 건반. [upper] 는 베이스를 뺀 나머지를 낮은 것부터 담는다. */
internal class VoicedKeys(val bass: Int, upper: List<Int>) {

    val upper: List<Int> = upper.distinct().sorted()

    val all: List<Int> get() = listOf(bass) + upper

    val pitchClasses: Set<Int> get() = all.map { it % SEMITONES_PER_OCTAVE }.toSet()

    /** [note] 와 이름이 같은 음을 하나 더 넣는다. 맨 윗소리가 가락이라 되도록 그 아래에, 부딪치지 않을 만큼 떼어 둔다. */
    fun inserting(note: Int): VoicedKeys {
        val top = upper.last()
        val key = (bass + 1..top + SEMITONES_PER_OCTAVE).filter { it.isSameNoteAs(note) }.minWith(
            compareBy({ !isClear(bass, (upper + it).sorted()) }, { it > top }, { it > top - TOP_GAP }, { top - it }),
        )
        return VoicedKeys(bass, upper + key)
    }
}

/**
 * 놓기 전의 화음. [shape] 은 모양이 곧 그 화음일 때만 있고, 맨 아래 음에서 잰 거리를 낮은 것부터 담는다. [bass] 는 베이스가 짚는 음의
 * 종류다.
 */
internal class ChordTones(val root: Int, val intervals: Set<Int>, val shape: List<Int>? = null, val bass: Int = root) {

    constructor(chord: Chord) : this(
        root = chord.root.pitchClass,
        intervals = chord.kind.pitchClasses,
        shape = chord.kind.voicing.map { it.semitones }.takeIf { chord.kind.isDefinedByShape },
        bass = chord.bass.pitchClass,
    )

    val pitchClasses: Set<Int> = intervals.map { (root + it) % SEMITONES_PER_OCTAVE }.toSet()

    /** 장단을 가르는 음. 계류화음에서는 그 자리를 대신하는 음이다. */
    val third: Int? = listOf(4, 3, 5, 2).firstOrNull { it in intervals }
    val fifth: Int? = listOf(7, 6, 8).firstOrNull { it in intervals }
    val seventh: Int? = listOf(10, 11, 9).firstOrNull { it in intervals }

    /** 7도, 없으면 얹은 음. */
    val color: Int? = seventh ?: (intervals - setOfNotNull(0, third, fifth)).firstOrNull()

    /** 화음의 성격을 정하는 음. 베이스가 근음을 짚지 않으면 근음까지 들려야 그 화음이 된다. */
    val essentials: List<Int>
        get() {
            val tones = listOfNotNull(third, color ?: fifth)
            return (if (isSlash) listOf(0) + tones - (bass - root).mod(SEMITONES_PER_OCTAVE) else tones).distinct()
        }

    val isSlash: Boolean get() = bass != root

    /** 음이 같아도 이 종류의 모양으로 놓이면 그 화음이 된다. */
    val lookalikes: List<ChordKind> =
        if (shape == null) ChordKind.entries.filter { it.isDefinedByShape && it.pitchClasses == intervals } else emptyList()

    /**
     * 베이스와 맨 윗소리 [top] 사이에 놓을 음. 베이스가 들리지 않아도 같은 화음이도록 근음도 담는다. 음이 넷 이상인 화음에서는
     * [top] 이 짚는 음을 겹치지 않는다.
     */
    fun innerIntervals(top: Int?): List<Int> = (if (top == null || intervals.size < 4) intervals else intervals - intervalOf(top)).toList()

    fun intervalOf(key: Int): Int = (key - root).mod(SEMITONES_PER_OCTAVE)

    operator fun contains(key: Int): Boolean = intervalOf(key) in intervals
}

/** 첫 화음이 단조면 자연단음계, 아니면 장음계. 화음에 없는 음을 고를 때 여기 든 것을 먼저 쓴다. */
internal fun homeScaleOf(tonic: Int, first: Set<Int>): Scale {
    val fromTonic = first.map { (it - tonic).mod(SEMITONES_PER_OCTAVE) }
    return if (3 in fromTonic && 4 !in fromTonic) Scale.AEOLIAN else Scale.IONIAN
}

/** 처음부터 둔 조. 없으면 첫 화음을 으뜸화음으로 본 것이다. */
internal val ChordProgression.home: Tonality get() = tonality ?: chords.first().asHome

/** 이 화음을 으뜸화음으로 본 조. */
internal val Chord.asHome: Tonality get() = Tonality(root, homeScaleOf(root.pitchClass, pitchClasses))

/**
 * 화음을 [voicing] 대로 놓는다. 앞 화음만 보고 놓으므로 뒤에 무엇을 이어도 그대로다. [melodyBottom] 이 있으면 거기부터는
 * 멜로디의 자리라, 맨 윗소리를 따로 두지 않고 모두 그 아래에 놓는다.
 *
 * 비용은 사람이 편곡한 팝 702곡(POP909)에서 베이스와 속소리가 놓인 높이, 맨 윗소리가 오르내린 폭에 맞춘 것이다.
 */
internal class ChordVoicer(private val voicing: ChordVoicing, val scale: Set<Int>, val melodyBottom: Int?) {

    /** 화음이 올라갈 수 있는 가장 높은 건반. */
    val ceiling: Int = melodyBottom?.minus(1) ?: HIGHEST_KEY

    private val bassGoal = if (voicing == ChordVoicing.WIDE || voicing == ChordVoicing.THICK) 41 else 43
    private val innerGoal = if (voicing == ChordVoicing.CLOSE) 60 else 57
    private val gapGoal = when (voicing) {
        ChordVoicing.OPEN -> 7
        ChordVoicing.SHELL -> 6
        ChordVoicing.WIDE -> 8
        else -> 4
    }

    /** 한 칸을 나눠 쓰는 둘이 같은 데로 향해야, 화음을 끼우고 빼도 뒤 화음의 높이가 밀리지 않는다. */
    fun place(chords: List<ChordInSlot>): List<VoicedKeys> = buildList {
        chords.forEach {
            add(place(ChordTones(it.chord), after = lastOrNull(), topGoalAt(it.slot), it.direction))
        }
    }

    fun place(chord: ChordTones, after: VoicedKeys?, topGoal: Int, direction: SoundDirection? = null): VoicedKeys {
        val directed = if (direction == null || after == null || melodyBottom != null) null else directed(chord, after, direction)
        if (directed != null) return directed
        val bass = bassOf(chord, after)
        if (chord.shape != null) {
            return VoicedKeys(bass, chord.shape.waysOver(bass).clearOver(bass).minBy { topCost(it.last(), chord, after, topGoal) })
        }
        if (melodyBottom != null) return VoicedKeys(bass, innerOf(chord, bass, top = null, after))
        return placeUnder(TOP_KEYS.filter { it in chord }.minBy { topCost(it, chord, after, topGoal) }, chord, after)
    }

    /**
     * 소리를 [after] 보다 [direction] 쪽에 놓는다. 머물거나 한 걸음만 가면 되는 화음은 바뀐 음만 옮기고, 나머지는 맨 윗소리가 가장
     * 가까운 음으로 간다. 그쪽에 놓을 데가 없으면 null 이다.
     */
    fun directed(chord: ChordTones, after: VoicedKeys, direction: SoundDirection): VoicedKeys? {
        stepped(chord, after, direction)?.let { return it }
        // 그쪽으로 가려고 멀리 뛰면 베이스만 튀어 들린다.
        val bass = BASS_KEYS.firstOrNull {
            it % SEMITONES_PER_OCTAVE == chord.bass && direction.leads(after.bass, it) && abs(it - after.bass) <= PERFECT_FIFTH
        } ?: bassOf(chord, after)
        val top = after.upper.last()
        val ways = if (chord.shape == null) {
            DIRECTED_TOP_KEYS.filter { it in chord }.sortedBy { abs(it - top) }.asSequence()
                .filter { direction.leads(top, it) }
                .map { innerOf(chord, bass, it, after) + it }
                // 낮은 데는 자리가 모자라 속소리가 맨 윗소리를 넘어가기도 한다. 그러면 낮추려던 화음이 높아진다.
                .filter { it.max() == it.last() }
        } else {
            chord.shape.waysOver(bass).sortedBy { abs(it.last() - top) }.asSequence().filter { direction.leads(top, it.last()) }
        }
        return ways.firstOrNull { isClear(bass, it) }?.let { VoicedKeys(bass, it) }
    }

    /** 베이스는 머물고 나머지도 머물거나 [direction] 쪽으로 한 걸음씩만 가면 되는 화음을 그렇게 놓은 것. 아니면 null 이다. */
    private fun stepped(chord: ChordTones, after: VoicedKeys, direction: SoundDirection): VoicedKeys? {
        if (chord.shape != null || after.bass % SEMITONES_PER_OCTAVE != chord.bass) return null
        val (held, leaving) = after.upper.partition { it in chord }
        val moved = leaving.map { key ->
            (1..2).map { if (direction == SoundDirection.UP) key + it else key - it }.firstOrNull { it in chord } ?: return null
        }
        val upper = (held + moved).distinct().sorted()
        val isWhole = spreadIntervalsOf(chord, upper.last()).all { interval -> upper.any { chord.intervalOf(it) == interval } }
        val isMoved = moved.isNotEmpty() && upper.size == after.upper.size
        return if (isMoved && isWhole && clashCost(upper, chord, listOf(after.bass) + upper) == 0.0 && isClear(after.bass, upper)) {
            VoicedKeys(after.bass, upper)
        } else {
            null
        }
    }

    /** 맨 윗소리를 [top] 에 둔 채 나머지를 놓는다. */
    fun placeUnder(top: Int, chord: ChordTones, after: VoicedKeys?): VoicedKeys {
        val bass = bassOf(chord, after)
        return VoicedKeys(bass, innerOf(chord, bass, top, after) + top)
    }

    private fun bassOf(chord: ChordTones, after: VoicedKeys?): Int = BASS_KEYS
        .filter { it % SEMITONES_PER_OCTAVE == chord.bass }
        .minBy { bassCost(it, after) }

    private fun bassCost(key: Int, after: VoicedKeys?): Double = 0.1 * abs(key - bassGoal) + stepCost(after?.bass, key)

    /** 맨 위가 근음이면 거기서 끝난 것처럼 들려 다음 화음으로 이어지지 않는다. */
    private fun topCost(key: Int, chord: ChordTones, after: VoicedKeys?, goal: Int): Double {
        val rootCost = if (chord.intervalOf(key) == 0) 0.6 else 0.0
        val distance = abs(key - if (melodyBottom == null) goal else ceiling)
        return ceilingCost(key, ceiling) + 0.28 * distance + rootCost + stepCost(after?.upper?.last(), key)
    }

    private fun innerOf(chord: ChordTones, bass: Int, top: Int?, after: VoicedKeys?): List<Int> {
        val ceiling = top?.minus(TOP_GAP) ?: ceiling
        fun placeCost(way: List<Int>): Double {
            val clash = clashCost(way, chord, keys = listOf(bass) + way + listOfNotNull(top))
            val hole = if (top == null) 0 else (top - way.last() - PERFECT_FIFTH).coerceAtLeast(0)
            val travel = after?.upper?.distanceTo(way + listOfNotNull(top)) ?: 0.0
            return ceilingCost(way.last(), ceiling) + clash + 0.5 * hole + 0.22 * travel
        }

        val stacks = stacksOf(chord).filter { it.first() > bass && isClear(bass, it) }
        if (stacks.isNotEmpty()) return stacks.minBy { placeCost(it) + stackCost(it, chord) }
        return spreadsOf(chord, bass, top).clearOver(bass).minBy { placeCost(it) + spreadCost(it) }
    }

    /** [way] 의 음이 반음으로 붙거나, 모두 놓은 [keys] 에 짧은 9도가 있거나 다른 화음의 모양이 될 때의 비용. */
    private fun clashCost(way: List<Int>, chord: ChordTones, keys: List<Int>): Double {
        val semitones = if (voicing == ChordVoicing.CLUSTER) 0 else way.zipWithNext().count { (low, high) -> high - low == 1 }
        // 짧은 9도는 어느 화음에서나 부딪친다. 그 음정으로 된 화음에서만 그대로 둔다.
        val minorNinths = if (1 in chord.intervals) 0 else keys.sumOf { low -> keys.count { it - low == SEMITONES_PER_OCTAVE + 1 } }
        val disguise = if (chord.lookalikes.any { it.hasShapeIn(keys) }) 9.0 else 0.0
        return 2.5 * semitones + 3.0 * minorNinths + disguise
    }

    /** 화음의 음을 저마다 울릴 수 있는 모든 자리에 놓아 본 것. */
    private fun spreadsOf(chord: ChordTones, bass: Int, top: Int?): List<List<Int>> {
        fun clear(lowest: Int) = generateSequence(lowest) { it + SEMITONES_PER_OCTAVE }.first { !isMuddy(bass, it) }
        val fixed = when (voicing) {
            // 베이스가 근음이 아니면 그 음 대신 근음을 겹쳐야 다른 화음으로 들리지 않는다.
            ChordVoicing.THICK -> listOfNotNull(clear(chord.root.inOctaveFrom(bass + 1)), top?.minus(SEMITONES_PER_OCTAVE))
            ChordVoicing.WIDE -> if (chord.isSlash) emptyList() else listOf(
                clear(bass + (chord.fifth ?: PERFECT_FIFTH)),
                bass + SEMITONES_PER_OCTAVE + (chord.third ?: chord.fifth ?: PERFECT_FIFTH),
            )
            else -> emptyList()
        }
        return spreadIntervalsOf(chord, top).fold(listOf(fixed)) { ways, interval ->
            val places = INNER_KEYS.filter { it > bass && chord.intervalOf(it) == interval }
            ways.flatMap { way -> places.map { way + it } }
        }.map { it.distinct().sorted() }
    }

    private fun spreadIntervalsOf(chord: ChordTones, top: Int?): List<Int> = when (voicing) {
        ChordVoicing.SHELL -> chord.essentials
        ChordVoicing.WIDE -> if (chord.isSlash) chord.essentials else listOf(chord.color ?: 0)
        ChordVoicing.OPEN -> chord.innerIntervals(top).withoutFifthOver(4, chord)
        ChordVoicing.THICK -> (chord.intervals - 0).toList().withoutFifthOver(3, chord).take(3)
        ChordVoicing.CLOSE, ChordVoicing.FOURTHS, ChordVoicing.CLUSTER -> chord.innerIntervals(top)
    }

    /** 음이 [count] 개를 넘으면 빠져도 가장 덜 달라지는 5도를 뺀다. */
    private fun List<Int>.withoutFifthOver(count: Int, chord: ChordTones): List<Int> =
        if (size > count) this - listOfNotNull(chord.fifth).toSet() else this

    private fun spreadCost(way: List<Int>): Double =
        0.35 * way.zipWithNext { low, high -> abs(high - low - gapGoal) }.sum() + 0.12 * abs(way.average() - innerGoal)

    /** 4도나 2도로 쌓은 세 음. 화음에 없는 음은 [scale] 에서 빌린다. */
    private fun stacksOf(chord: ChordTones): List<List<Int>> {
        val (lowest, steps) = when (voicing) {
            ChordVoicing.FOURTHS -> 48..60 to 5..6
            ChordVoicing.CLUSTER -> 54..66 to 1..3
            else -> return emptyList()
        }
        val notes = scaleOver(chord.root, chord.pitchClasses, scale)
        return lowest.flatMap { low -> steps.flatMap { first -> steps.map { second -> listOf(low, low + first, low + first + second) } } }
            .filter { way -> way.all { it % SEMITONES_PER_OCTAVE in notes } }
    }

    /** 화음의 음보다 반음 높은 음은 그 화음을 가린다. */
    private fun stackCost(way: List<Int>, chord: ChordTones): Double {
        val borrowed = way.filterNot { it in chord }
        val hasCharacter = way.any { chord.intervalOf(it) == chord.third || chord.intervalOf(it) == chord.seventh }
        val blandness = if (hasCharacter) 0.0 else 4.0
        return 0.15 * abs(way.average() - 59) + 0.8 * borrowed.size + 3.0 * borrowed.count { it - 1 in chord } + blandness
    }
}

/** 베이스와 맨 윗소리가 앞 화음에서 움직이는 비용. 제자리에 머물러도, 멀리 뛰어도 가락으로 들리지 않는다. */
internal fun stepCost(from: Int?, to: Int): Double = when (from?.let { abs(to - it) }) {
    null, 1, 2 -> 0.0
    3, 4 -> 0.3
    in 5..7 -> 0.6
    0 -> 0.8
    in 8..12 -> 2.0
    else -> 9.0
}

private fun ceilingCost(key: Int, ceiling: Int): Double = 8.0 * (key - ceiling).coerceAtLeast(0)

internal fun isClear(bass: Int, upper: List<Int>): Boolean =
    (listOf(bass) + upper).zipWithNext().none { (low, high) -> isMuddy(low, high) }

/** 이 모양을 [bass] 위 어느 옥타브에 띄울 수 있는지. */
private fun List<Int>.waysOver(bass: Int): List<List<Int>> =
    listOf(0, 1, 2).map { octave -> map { bass + it + octave * SEMITONES_PER_OCTAVE } - bass }.filter { it.last() <= HIGHEST_KEY }

/** 뭉개지지 않는 자리만. 그런 자리가 없으면 있는 것이라도 쓴다. */
private fun List<List<Int>>.clearOver(bass: Int): List<List<Int>> = filter { isClear(bass, it) }.ifEmpty { this }

/** 두 화음의 성부가 움직이는 거리. 음 수가 다르면 저마다 가장 가까운 음까지 잰다. */
private fun List<Int>.distanceTo(others: List<Int>): Double =
    if (size == others.size) zip(others) { from, to -> abs(to - from) }.sum().toDouble() else (gapTo(others) + others.gapTo(this)) / 2.0

private fun List<Int>.gapTo(others: List<Int>): Int = sumOf { key -> others.minOf { abs(it - key) } }
