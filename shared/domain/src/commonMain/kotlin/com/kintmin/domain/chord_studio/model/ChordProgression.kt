package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName

/** 이은 화음. [preceding] 은 만들던 곡에서 이미 울린 앞 화음이다. 거기 이어 고르고 이어 치지만 다시 치지는 않는다. */
data class ChordProgression(val links: List<LinkedChord>, val preceding: List<Chord> = emptyList()) {

    constructor(first: Chord) : this(listOf(LinkedChord(first, move = null)))

    constructor(first: ChordKind) : this(Chord(PitchName(PitchLetter.C), first))

    val chords: List<Chord> get() = links.map { it.chord }

    val allChords: List<Chord> get() = preceding + chords

    operator fun plus(next: LinkedChord): ChordProgression = copy(links = links + next)

    fun take(count: Int): ChordProgression = copy(links = links.take(count))

    /** [root] 에서 시작하도록 통째로 옮긴 것. */
    fun startingOn(root: PitchName): ChordProgression {
        val distance = root.aboveC - chords.first().root.aboveC
        return copy(links = links.map { it.copy(chord = it.chord.copy(root = it.chord.root + distance).simplest) })
    }

    /** [index] 번째 화음을 앞 화음에서 넘어가는 대로. */
    fun sampleAt(index: Int): ChordSample.Linked =
        ChordSample.Linked(take(index + 1), from = (index - 1).coerceAtLeast(0))
}
