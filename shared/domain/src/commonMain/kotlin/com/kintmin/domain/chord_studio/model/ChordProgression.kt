package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Tonality

/**
 * 이은 화음. [preceding] 은 만들던 곡에서 이미 울린 앞 화음이다. 거기 이어 고르고 이어 치지만 다시 치지는 않는다. [tonality] 는
 * 처음부터 조를 두고 지은 흐름에만 있다. [returns] 는 곡의 처음으로 돌아가는 때들로, 가락도 거기서 처음으로 돌아간다. 칸의 가운데에서도
 * 돌아가므로 [LinkedChord.halves] 처럼 반 칸으로 센다.
 */
data class ChordProgression(
    val links: List<LinkedChord>,
    val preceding: List<Chord> = emptyList(),
    val tonality: Tonality? = null,
    val returns: Set<Int> = emptySet(),
) {

    constructor(first: Chord) : this(listOf(LinkedChord(first, move = null)))

    constructor(first: ChordKind) : this(Chord(PitchName(PitchLetter.C), first))

    val chords: List<Chord> get() = links.map { it.chord }

    val allChords: List<Chord> get() = preceding + chords

    /** 조를 모르면 첫 화음을 으뜸화음으로 본다. */
    val tonic: PitchName get() = tonality?.tonic ?: chords.first().root

    internal val halves: Int get() = links.sumOf { it.halves }

    /** 이은 화음이 걸친 칸 수. 끝 화음은 칸의 가운데에서 그치기도 한다. */
    val slotCount: Int get() = halves.toSlot()

    /** [returns] 가 드는 칸. 칸의 가운데에서 돌아가면 가락은 그다음 칸부터 처음으로 돌아간다. */
    val returnSlots: Set<Int> get() = returns.map { it.toSlot() }.toSet()

    private fun Int.toSlot(): Int = (this + 1) / LinkedChord.HALVES_IN_SLOT

    operator fun plus(next: LinkedChord): ChordProgression = copy(links = links + next)

    operator fun plus(phrase: ChordPhrase): ChordProgression = copy(
        links = links + phrase.links,
        tonality = tonality ?: phrase.tonality,
        returns = if (phrase.goal == PhraseGoal.OPENING) returns + halves else returns,
    )

    fun take(count: Int): ChordProgression = copy(links = links.take(count))

    /** [root] 에서 시작하도록 통째로 옮긴 것. */
    fun startingOn(root: PitchName): ChordProgression = movedBy(root.aboveC - chords.first().root.aboveC)

    /** 으뜸음이 [tonic] 이 되도록 통째로 옮긴 것. */
    fun movedTo(tonic: PitchName): ChordProgression = movedBy(tonic.aboveC - this.tonic.aboveC)

    /** 제자리면 화음의 이름까지 그대로 둔다. */
    private fun movedBy(distance: Interval): ChordProgression = if (distance == Interval.UNISON) {
        this
    } else {
        copy(
            links = links.map { it.copy(chord = it.chord.copy(root = it.chord.root + distance).simplest) },
            tonality = tonality?.let { it.copy(tonic = it.tonic + distance) },
        )
    }

    /** [index] 번째 화음을 앞 화음에서 넘어가는 대로. */
    fun sampleAt(index: Int): ChordSample.Linked =
        ChordSample.Linked(take(index + 1), from = (index - 1).coerceAtLeast(0))
}
