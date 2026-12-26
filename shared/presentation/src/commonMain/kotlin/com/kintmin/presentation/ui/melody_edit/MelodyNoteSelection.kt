package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.ui.melody_edit.view.MelodyRollRow

/** 고르기 사각형. 드럼은 줄 순서와 음높이 순서가 달라 줄 번호로 갖는다. */
data class MelodySelectionBox(val fromTick: Int, val toTick: Int, val fromRow: Int, val toRow: Int)

internal fun List<MelodyRollRow>.rowOf(midi: Int): Int = indexOfFirst { it.midi == midi }

internal fun List<MelodyNote>.indicesIn(box: MelodySelectionBox, rows: List<MelodyRollRow>): Set<Int> {
    val ticks = minOf(box.fromTick, box.toTick)..maxOf(box.fromTick, box.toTick)
    val rowRange = minOf(box.fromRow, box.toRow)..maxOf(box.fromRow, box.toRow)
    return indices.filterTo(mutableSetOf()) { index ->
        val note = this[index]
        note.startTick <= ticks.last && note.endTick > ticks.first && rows.rowOf(note.midi) in rowRange
    }
}

/** 복제본을 뒤로 미는 거리. 마지막 음이 마디 끝까지 차지 않은 리듬도 다음 마디의 같은 박에 놓이게 한다. */
internal fun duplicateOffsetTick(notes: Collection<MelodyNote>, score: MelodyScore): Int {
    val span = notes.maxOf { it.endTick } - notes.minOf { it.startTick }
    val bar = score.ticksPerBar
    val beat = bar / score.beatsPerBar
    return listOf(beat, beat * 2).firstOrNull { it >= span && bar % it == 0 } ?: ((span + bar - 1) / bar * bar)
}

/** [placed] 에 덮이거나 같은 자리에서 시작하는 같은 높이의 음표를 뺀 순번들. 남기면 보이지 않는데 소리는 난다. */
internal fun List<MelodyNote>.indicesNotCoveredBy(placed: Set<Int>): List<Int> = indices.filter { index ->
    val note = this[index]
    index in placed || placed.none {
        val cover = this[it]
        note.midi == cover.midi && (
            note.startTick == cover.startTick || note.startTick > cover.startTick && note.endTick <= cover.endTick
        )
    }
}
