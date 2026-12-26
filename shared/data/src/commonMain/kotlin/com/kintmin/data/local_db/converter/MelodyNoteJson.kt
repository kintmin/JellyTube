package com.kintmin.data.local_db.converter

import com.kintmin.domain.melody_studio.model.MelodyNote

/** 다섯째 값은 건반 사이의 음에만 있다. */
internal fun List<MelodyNote>.toJson(): List<List<Int>> = map { note ->
    listOf(note.startTick, note.lengthTick, note.midi, note.velocity) + listOf(note.cents).filter { it != 0 }
}

internal fun List<List<Int>>.toMelodyNotes(): List<MelodyNote> = map { note ->
    val (start, length, midi, velocity) = note
    MelodyNote(start, length, midi, velocity, cents = note.getOrElse(4) { 0 })
}
