package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.melody_studio.model.MelodyNote

/** 앞의 곡과 같은 때 같은 음을 부르는 것이 이보다 많으면 바뀐 줄 모른다. */
private const val MAX_SHARED_NOTES = 0.4

/**
 * 이 테마로 바꿔 들을 곡을 차례대로 낸다. [songs] 는 흐름마다 테마가 정한 대로 부르는 곡이고 그 첫째가 맨 먼저 온다. 그 뒤로는 흐름과
 * 가락만 바꾸고, 바로 앞의 곡과 비슷한 것은 건너뛴다. 그려 봐야 비슷한지 알 수 있어, 달라고 할 때마다 하나씩 그린다.
 */
fun SongTheme.browse(songs: List<ChordSample.Varied>, placement: ChordPlacement?): Sequence<ChordSample.Varied> = sequence {
    var last = songs.first()
    var lastNotes = notesOf(last, placement)
    val heard = mutableSetOf(lastNotes)
    yield(last)
    val shapes = feelings.flatMap(::tuneShapesFor).distinct()
    repeat(songs.size) {
        shapes.forEachIndexed { index, shape ->
            // 리듬이 도는 주기와 어긋나게 돌려야 한 흐름에 늘 같은 리듬이 붙지 않는다.
            val base = songs[(heard.size + heard.size / songs.size) % songs.size]
            val song = base.copy(tune = drawTune(base, placement, shape, after = placement?.lastTuneKey, seed = index))
            val notes = notesOf(song, placement)
            // 리듬까지 같으면 화음이 달라도 같은 곡의 뒷부분처럼 들린다.
            val isAlike = song.tune?.rhythm == last.tune?.rhythm || sharedRatio(notes, lastNotes) > MAX_SHARED_NOTES
            if (!isAlike && heard.add(notes)) {
                last = song
                lastNotes = notes
                yield(song)
            }
        }
    }
}

private fun notesOf(song: ChordSample.Varied, placement: ChordPlacement?): Set<Pair<Int, Int>> =
    singTune(song, placement)?.notes.orEmpty().map { it.startTick to it.midi }.toSet()

private fun sharedRatio(one: Set<Pair<Int, Int>>, other: Set<Pair<Int, Int>>): Double =
    (one intersect other).size.toDouble() / maxOf(one.size, other.size, 1)
