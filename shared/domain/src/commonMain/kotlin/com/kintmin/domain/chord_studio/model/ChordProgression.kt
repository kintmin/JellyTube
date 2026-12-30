package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Tonality

/**
 * 이은 화음. [preceding] 은 만들던 곡에서 이미 울린 앞 화음이다. 거기 이어 고르고 이어 치지만 다시 치지는 않는다. [tonality] 는
 * 처음부터 조를 두고 지은 흐름에만 있다. [returns] 는 곡의 처음으로 돌아가는 칸들로, 가락도 거기서 처음으로 돌아간다.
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

    /** 이은 화음이 차지하는 칸 수. 끝에 반 칸이 남으면 끝 화음이 채워 울린다. */
    val slotCount: Int get() = (links.sumOf { it.halves } + 1) / LinkedChord.HALVES_IN_SLOT

    /** 끝 화음이 채워 울리던 데까지 제 길이로 삼은 것. 그래야 뒤에 이어도 들리던 길이가 그대로다. */
    internal val filledLinks: List<LinkedChord>
        get() {
            val left = slotCount * LinkedChord.HALVES_IN_SLOT - links.sumOf { it.halves }
            return if (left == 0) links else links.dropLast(1) + links.last().run { copy(halves = halves + left) }
        }

    operator fun plus(next: LinkedChord): ChordProgression = copy(links = filledLinks + next)

    operator fun plus(phrase: ChordPhrase): ChordProgression = copy(
        links = filledLinks + phrase.links,
        tonality = tonality ?: phrase.tonality,
        returns = if (phrase.goal == PhraseGoal.OPENING) returns + slotCount else returns,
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
