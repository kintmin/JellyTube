package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

/** [index] 번 레이어를 지운 악보. 붙인 화음의 흐름은 남은 레이어를 계속 가리킨다. */
fun MelodyScore.withoutLayer(index: Int): MelodyScore = copy(
    layers = layers.filterIndexed { at, _ -> at != index },
    chordSections = chordSections.map { section -> section.copy(parts = section.parts.map { it.afterRemovingLayer(index) }) },
).withoutSilentSections()

private fun ChordPart.afterRemovingLayer(index: Int): ChordPart = when {
    layerIndex == null || layerIndex < index -> this
    layerIndex == index -> copy(layerIndex = null)
    else -> copy(layerIndex = layerIndex - 1)
}

/** [before] 에서 음표를 고친 악보. 부분의 음표를 모두 같은 만큼 옮겼으면 흐름도 따라가고, 음표를 모두 지운 흐름은 없어진다. */
fun MelodyScore.trackingChordsFrom(before: MelodyScore): MelodyScore {
    if (chordSections.isEmpty()) return this
    val hasSameSections = chordSections == before.chordSections
    val tracked = if (!hasSameSections) this else copy(
        chordSections = chordSections.map { section ->
            section.copy(parts = section.parts.map { it.copy(startTick = it.startTick + shiftOf(section, it, before)) })
        },
    )
    return tracked.withoutSilentSections()
}

private fun MelodyScore.shiftOf(section: ChordSection, part: ChordPart, before: MelodyScore): Int {
    val old = before.notesLayerOf(part) ?: return 0
    val new = notesLayerOf(part) ?: return 0
    if (new === old || new.notes.size != old.notes.size) return 0
    val shifts = before.noteIndicesOf(section, part).map { new.notes[it].startTick - old.notes[it].startTick }.distinct()
    return shifts.singleOrNull() ?: 0
}

private fun MelodyScore.withoutSilentSections(): MelodyScore = copy(
    chordSections = chordSections.filter { section -> section.parts.any { noteIndicesOf(section, it).isNotEmpty() } },
)

/** [section] 의 [part] 에 드는 음표. 다른 구간의 부분과 겹치면 나중에 시작한 쪽의 것이다. */
internal fun MelodyScore.noteIndicesOf(section: ChordSection, part: ChordPart): List<Int> {
    val notes = notesLayerOf(part)?.notes ?: return emptyList()
    val nextStart = chordSections.flatMap { it.parts }
        .filter { it.layerIndex == part.layerIndex && it.startTick > part.startTick }
        .minOfOrNull { it.startTick } ?: Int.MAX_VALUE
    val range = part.startTick until minOf(part.startTick + section.lengthTick, nextStart)
    return notes.indices.filter { notes[it].startTick in range }
}

private fun MelodyScore.notesLayerOf(part: ChordPart): MelodyNoteLayer? = part.layerIndex?.let { layers[it] as MelodyNoteLayer }
