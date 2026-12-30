package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.LinkedChord.Companion.HALVES_IN_SLOT
import com.kintmin.domain.chord_studio.model.SoundDirection

/** [index] 번째 화음을 앞 화음보다 높이거나 낮출 수 있는가. 앞 화음이 있고, 맨 윗소리가 가락 구실을 할 때다. */
fun ChordSample.Varied.canDirect(index: Int, placement: ChordPlacement?): Boolean =
    (index > 0 || progression.preceding.isNotEmpty()) && hasTopLine(placement)

/**
 * [song] 의 [index] 번째 자리에서 앞 화음보다 [direction] 쪽으로 놓을 수 있는 화음만 그쪽으로 놓은 것. 베이스까지 그쪽으로 가는 것을
 * 앞에 둔다. 윗소리만 가고 베이스가 거꾸로 가면 그쪽으로 간다는 느낌이 덜하다.
 */
fun List<LinkedChord>.heading(
    direction: SoundDirection,
    song: ChordSample.Varied,
    index: Int,
    placement: ChordPlacement?,
): List<LinkedChord> {
    val before = song.progression.take(index)
    val played = voicedProgressionOf(song.copy(progression = before), placement)
    val last = (played.chords.lastOrNull() ?: return emptyList()).keys
    val topGoal = topGoalAt(before.preceding.size + before.links.sumOf { it.halves } / HALVES_IN_SLOT)
    return mapNotNull { link ->
        played.voicer.directed(ChordTones(link.chord), last, topGoal, direction)?.let { link.copy(direction = direction) to it.bass }
    }.sortedBy { (_, bass) -> bass != last.bass && !direction.leads(last.bass, bass) }.map { it.first }
}
