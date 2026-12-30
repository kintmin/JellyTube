package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.LinkedChord.Companion.HALVES_IN_SLOT
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.musictheory.ChordMove

/** [index] 번째 화음을 앞 화음보다 높이거나 낮출 수 있는가. 앞 화음이 있고, 맨 윗소리가 가락 구실을 할 때다. */
fun ChordSample.Varied.canDirect(index: Int, placement: ChordPlacement?): Boolean =
    (index > 0 || progression.preceding.isNotEmpty()) && hasTopLine(placement)

/** 어떻게 놓아도 화음이 옮겨 가는 길 자체가 오르거나 내려앉는 것으로 들리는 쪽. 어느 쪽도 아니면 null 이다. */
val ChordMove.leaning: SoundDirection?
    get() = when (this) {
        in RISING_MOVES -> SoundDirection.UP
        in SINKING_MOVES -> SoundDirection.DOWN
        else -> null
    }

private val RISING_MOVES = setOf(
    ChordMove.LYDIAN_SUPERTONIC, ChordMove.FLAT_MEDIANT, ChordMove.SUBDOMINANT_TO_DOMINANT, ChordMove.TONIC_SUSPENSION,
    ChordMove.SUBDOMINANT_TO_SUSPENDED_DOMINANT, ChordMove.PLANING_UP_SEMITONE,
)
private val SINKING_MOVES = setOf(
    ChordMove.SUBDOMINANT_TO_MEDIANT, ChordMove.SUBDOMINANT_OF_MINOR, ChordMove.NEAPOLITAN, ChordMove.MEDIANT_TO_SUPERTONIC,
    ChordMove.MINOR_PLAGAL_CADENCE, ChordMove.PASSING_DIMINISHED_DOWN, ChordMove.BLUES_FIVE_TO_FOUR,
    ChordMove.HALF_DIMINISHED_DESCENT, ChordMove.DOMINANT_TO_SUBDOMINANT, ChordMove.LINE_CLICHE, ChordMove.PLANING_DOWN,
)

/**
 * [song] 의 [index] 번째 자리에서 앞 화음보다 [direction] 쪽으로 놓을 수 있는 화음만 그쪽으로 놓은 것. 길 자체가 거꾸로 들리는 것을
 * 맨 뒤에, 베이스까지 그쪽으로 가는 것을 앞에 둔다. 윗소리만 가고 나머지가 거꾸로 가면 그쪽으로 간다는 느낌이 덜하다.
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
    }.sortedWith(
        compareBy<Pair<LinkedChord, Int>> { (link) -> link.move?.leaning.let { it != null && it != direction } }
            .thenBy { (_, bass) -> bass != last.bass && !direction.leads(last.bass, bass) }
            .thenBy { (link) -> link.move?.leaning != direction },
    ).map { it.first }
}
