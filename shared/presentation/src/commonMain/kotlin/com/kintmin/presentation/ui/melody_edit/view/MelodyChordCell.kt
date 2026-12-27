package com.kintmin.presentation.ui.melody_edit.view

import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 곡에 붙인 [sectionIndex] 번째 흐름의 [link] 번째 화음이 시간축에서 차지하는 칸. */
internal data class MelodyChordCell(val sectionIndex: Int, val link: Int, val startTick: Int, val endTick: Int)

/** 두 흐름이 겹친 데는 나중에 시작한 흐름의 화음만 보인다. */
internal fun MelodyScore.chordCells(): List<MelodyChordCell> {
    val sections = chordSections.withIndex().sortedBy { (_, section) -> section.startTick }
    return sections.flatMapIndexed { order, (index, section) ->
        val covering = sections.drop(order + 1).map { (_, later) -> later.startTick until later.endTick }
        section.cells(index).mapNotNull { it.outside(covering) }
    }
}

/** 한 화음을 잇달아 여러 번 짚는 방식도 있다. */
private fun ChordSection.cells(index: Int): List<MelodyChordCell> {
    val changes = cues.filterIndexed { at, cue -> at == 0 || cues[at - 1].chordIndex != cue.chordIndex }
    val ends = changes.drop(1).map { it.startTick } + lengthTick
    return changes.zip(ends) { cue, end -> MelodyChordCell(index, cue.chordIndex, startTick + cue.startTick, startTick + end) }
}

/** [covering] 은 시작한 순서다. */
private fun MelodyChordCell.outside(covering: List<IntRange>): MelodyChordCell? {
    val start = covering.fold(startTick) { tick, range -> if (tick in range) range.last + 1 else tick }
    val end = covering.map { it.first }.firstOrNull { it > start }?.coerceAtMost(endTick) ?: endTick
    return copy(startTick = start, endTick = end).takeIf { start < end }
}
