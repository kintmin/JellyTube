package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

/** [index] 번 레이어를 지운 악보. 붙인 화음의 흐름은 남은 레이어를 계속 가리킨다. */
fun MelodyScore.withoutLayer(index: Int): MelodyScore = copy(layers = layers.filterIndexed { at, _ -> at != index })
    .mappingParts { _, part -> part.afterRemovingLayer(index) }

private fun ChordPart.afterRemovingLayer(index: Int): ChordPart = when {
    layerIndex == null || layerIndex < index -> this
    layerIndex == index -> copy(layerIndex = null)
    else -> copy(layerIndex = layerIndex - 1)
}

/** [before] 에서 음표만 고친 악보. 부분의 음표를 모두 같은 만큼 옮겼으면 흐름도 따라가고, 음표를 모두 지운 부분은 흐름에서도 덜어 낸다. */
fun MelodyScore.trackingChordsFrom(before: MelodyScore): MelodyScore {
    val moved = copy(chordSections = before.chordSections).mappingParts { section, part ->
        part.copy(startTick = part.startTick + shiftOf(section, part, before))
    }
    return moved.mappingParts { section, part ->
        if (moved.noteIndicesOf(section, part).isEmpty()) part.copy(layerIndex = null) else part
    }
}

private fun MelodyScore.shiftOf(section: ChordSection, part: ChordPart, before: MelodyScore): Int {
    val old = before.notesLayerOf(part) ?: return 0
    val new = notesLayerOf(part) ?: return 0
    if (new === old || new.notes.size != old.notes.size) return 0
    val shifts = before.noteIndicesOf(section, part).map { new.notes[it].startTick - old.notes[it].startTick }.distinct()
    return shifts.singleOrNull() ?: 0
}

private fun MelodyScore.mappingParts(change: (ChordSection, ChordPart) -> ChordPart): MelodyScore = copy(
    chordSections = chordSections.mapNotNull { section ->
        section.copy(parts = section.parts.map { change(section, it) }).withoutLostTune()
            .takeIf { new -> new.parts.any { it.layerIndex != null } }
    },
)

/** 가락을 덜어 냈으면 새로 고를 수 있게 흐름에서도 뺀다. 화음은 그 가락 아래에 놓았던 그대로 둔다. */
private fun ChordSection.withoutLostTune(): ChordSection {
    val tune = parts.find { it.role == ChordRole.TUNE && it.layerIndex == null } ?: return this
    return copy(
        song = song.copy(tune = null),
        setting = setting.copy(
            melodyBottom = setting.melodyBottom ?: TUNE_BOTTOM,
            melody = if (song.variation.followsMelody) checkNotNull(singTune(song, alone)).notes else emptyList(),
        ),
        parts = parts - tune,
    )
}

/** [section] 의 [part] 에 드는 음표. */
internal fun MelodyScore.noteIndicesOf(section: ChordSection, part: ChordPart): List<Int> {
    val notes = notesLayerOf(part)?.notes ?: return emptyList()
    val range = part.startTick until minOf(part.startTick + section.lengthTick, nextStartAfter(part))
    return notes.indices.filter { notes[it].startTick in range }
}

/** 같은 레이어에서 [part] 다음 부분이 시작하는 때. 둘이 겹치면 여기부터는 다음 부분의 것이다. */
internal fun MelodyScore.nextStartAfter(part: ChordPart): Int = chordSections.flatMap { it.parts }
    .filter { it.layerIndex == part.layerIndex && it.startTick > part.startTick }
    .minOfOrNull { it.startTick } ?: Int.MAX_VALUE

private fun MelodyScore.notesLayerOf(part: ChordPart): MelodyNoteLayer? = part.layerIndex?.let { layers[it] as MelodyNoteLayer }
