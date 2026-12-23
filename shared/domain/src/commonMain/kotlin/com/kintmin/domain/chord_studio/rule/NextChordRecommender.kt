package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordMove

/** [progression] 뒤에 올 화음. 처음 화음으로 돌아가는 것이 맨 앞이고 나머지는 느낌 순서다. 같은 화음은 한 번만 권한다. */
fun recommendNextChords(progression: ChordProgression): List<LinkedChord> {
    val chords = progression.links.map { it.chord }
    val nexts = buildMap<ChordMove, Chord> {
        ChordMove.entries.forEach { move ->
            move.nextOf(chords).firstOrNull { next -> values.none { it.isEnharmonicWith(next) } }?.let { put(move, it) }
        }
    }
    return nexts.entries
        .sortedWith(
            compareByDescending<Map.Entry<ChordMove, Chord>> { it.value.isEnharmonicWith(chords.first()) }
                .thenBy { it.key.impression.feelings.first() },
        )
        .map { (move, chord) -> LinkedChord(chord, move) }
}

/** [chords] 를 차례로 잇는다. 넘어가는 길에 이름이 있으면 함께 담는다. */
fun progressionOf(chords: List<Chord>): ChordProgression = ChordProgression(
    chords.mapIndexed { index, chord ->
        val before = chords.take(index)
        val move = ChordMove.entries.takeIf { before.isNotEmpty() }?.firstOrNull { move ->
            move.nextOf(before).any { it.isEnharmonicWith(chord) }
        }
        LinkedChord(chord, move)
    },
)
