package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName

private val C = PitchName(PitchLetter.C)

/** 이은 화음. [links] 는 도에서 시작한 것으로 담고, 부르거나 울릴 때는 [start] 로 옮긴 [chords] 를 쓴다. */
data class ChordProgression(val links: List<LinkedChord>, val start: PitchName = C) {

    constructor(first: ChordKind) : this(listOf(LinkedChord(Chord(C, first), move = null)))

    val chords: List<Chord> get() = links.map { it.chord.copy(root = it.chord.root + start.aboveC).simplest }

    operator fun plus(next: LinkedChord): ChordProgression = copy(links = links + next)

    fun take(count: Int): ChordProgression = copy(links = links.take(count))

    /** [index] 번째 화음을 앞 화음에서 넘어가는 대로. */
    fun sampleAt(index: Int): ChordSample.Linked =
        ChordSample.Linked(take(index + 1), from = (index - 1).coerceAtLeast(0))
}
