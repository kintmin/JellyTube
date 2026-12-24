package com.kintmin.data.local_db.converter

import com.kintmin.domain.melody_studio.model.MelodyNote

internal fun List<MelodyNote>.toJson(): List<List<Int>> = map { listOf(it.startTick, it.lengthTick, it.midi, it.velocity) }

internal fun List<List<Int>>.toMelodyNotes(): List<MelodyNote> =
    map { (start, length, midi, velocity) -> MelodyNote(start, length, midi, velocity) }
