package com.kintmin.domain.karaoke_pitch.model

/**
 * 음표 편집 화면이 고치는 음표 목록.
 *
 * - [notes] 는 시작 순으로 정렬되어 있고 서로 겹치지 않는다. 가이드음이 한 번에 한 음만 낸다.
 * - 모든 조작은 새 인스턴스를 돌려준다. 규칙을 어기는 값은 가능한 범위로 맞추고, 맞출 자리가 없으면
 *   그대로 둔다.
 */
data class PitchNoteSheet(
    val durationMs: Long,
    val notes: List<PitchNote>,
) {

    enum class Edge { Start, End }

    companion object {

        const val NEW_NOTE_MS = 300L

        /** 앞뒤에 음표가 없을 때 새 음표의 높이. C4. */
        const val DEFAULT_MIDI = 60

        /** 이 클래스가 지키는 규칙(정렬·겹치지 않음·길이·목소리 범위)을 따르는 목록인가. */
        fun isWellFormed(notes: List<PitchNote>): Boolean =
            notes.all { it.startMs >= 0 && it.endMs > it.startMs && it.midi in PitchNote.LOWEST_MIDI..PitchNote.HIGHEST_MIDI } &&
                notes.zipWithNext().all { (before, after) -> after.startMs >= before.endMs }

        /** 곡 길이를 모르거나 분석 결과가 조금 넘치면 마지막 음표의 끝까지를 길이로 본다. */
        fun durationMsOf(audioDurationMs: Long?, notes: List<PitchNote>): Long =
            maxOf(audioDurationMs ?: 0L, notes.lastOrNull()?.endMs ?: 0L)
    }

    private val lastMs: Long get() = durationMsOf(durationMs, notes)

    fun noteIndexAt(ms: Long): Int? =
        notes.indexOfFirst { ms >= it.startMs && ms < it.endMs }.takeIf { it >= 0 }

    private fun nextStartMs(ms: Long): Long = notes.firstOrNull { it.startMs > ms }?.startMs ?: lastMs

    fun canInsert(atMs: Long): Boolean =
        atMs >= 0 && noteIndexAt(atMs) == null && nextStartMs(atMs) - atMs >= PitchNote.MIN_DURATION_MS

    /** [atMs] 에서 시작해 [NEW_NOTE_MS] 만큼, 다음 음표가 가까우면 그 앞까지 차지하는 음표를 넣는다. */
    fun insert(atMs: Long, midi: Int): PitchNoteSheet {
        if (!canInsert(atMs)) return this
        val note = PitchNote(
            startMs = atMs,
            endMs = minOf(atMs + NEW_NOTE_MS, nextStartMs(atMs)),
            midi = midi.coerceIn(PitchNote.LOWEST_MIDI, PitchNote.HIGHEST_MIDI),
        )
        return copy(notes = (notes + note).sortedBy { it.startMs })
    }

    /** 버튼으로 넣을 때의 높이. 노래는 이웃한 음과 가까우므로 바로 앞 음, 없으면 바로 뒤 음을 따른다. */
    fun midiNear(atMs: Long): Int =
        notes.lastOrNull { it.endMs <= atMs }?.midi
            ?: notes.firstOrNull { it.startMs >= atMs }?.midi
            ?: DEFAULT_MIDI

    fun delete(indices: Set<Int>): PitchNoteSheet = copy(notes = notes.filterIndexed { i, _ -> i !in indices })

    /** 시간 [fromMs]~[toMs] 와 높이 [lowMidi]~[highMidi] 에 걸친 음표들. 양 끝은 어느 쪽으로 주어도 된다. */
    fun indicesIn(fromMs: Long, toMs: Long, lowMidi: Int, highMidi: Int): Set<Int> {
        val startMs = minOf(fromMs, toMs)
        val endMs = maxOf(fromMs, toMs)
        val midiRange = minOf(lowMidi, highMidi)..maxOf(lowMidi, highMidi)
        return notes.indices.filter { notes[it].endMs > startMs && notes[it].startMs <= endMs && notes[it].midi in midiRange }.toSet()
    }

    /** 하나라도 목소리 범위를 넘으면 옮기지 않는다. 일부만 옮기면 고른 음들 사이의 음정이 깨진다. */
    fun canTranspose(indices: Set<Int>, semitones: Int): Boolean =
        indices.isNotEmpty() && indices.all { it in notes.indices && notes[it].midi + semitones in PitchNote.LOWEST_MIDI..PitchNote.HIGHEST_MIDI }

    fun transpose(indices: Set<Int>, semitones: Int): PitchNoteSheet {
        if (!canTranspose(indices, semitones)) return this
        return copy(notes = notes.mapIndexed { i, note -> if (i in indices) note.copy(midi = note.midi + semitones) else note })
    }

    fun setMidi(index: Int, midi: Int): PitchNoteSheet {
        if (index !in notes.indices) return this
        return replace(index, notes[index].copy(midi = midi.coerceIn(PitchNote.LOWEST_MIDI, PitchNote.HIGHEST_MIDI)))
    }

    /** 음표 한쪽 끝을 [toMs] 로 옮긴다. 이웃 음표, 0초, 곡 끝, 최소 길이 안으로 맞춘다. */
    fun resizeEdge(index: Int, edge: Edge, toMs: Long): PitchNoteSheet {
        if (index !in notes.indices) return this
        val note = notes[index]
        val resized = when (edge) {
            Edge.Start -> {
                val lower = notes.getOrNull(index - 1)?.endMs ?: 0L
                val upper = note.endMs - PitchNote.MIN_DURATION_MS
                if (lower > upper) return this
                note.copy(startMs = toMs.coerceIn(lower, upper))
            }

            Edge.End -> {
                val lower = note.startMs + PitchNote.MIN_DURATION_MS
                val upper = notes.getOrNull(index + 1)?.startMs ?: lastMs
                if (lower > upper) return this
                note.copy(endMs = toMs.coerceIn(lower, upper))
            }
        }
        return replace(index, resized)
    }

    /** 모든 음표를 [deltaMs] 만큼 옮긴다. 첫 음표가 0초 앞으로, 마지막 음표가 곡 끝 뒤로 나가지 않게 맞춘다. */
    fun shift(deltaMs: Long): PitchNoteSheet {
        val first = notes.firstOrNull() ?: return this
        val applied = deltaMs.coerceIn(-first.startMs, maxOf(0L, durationMs - notes.last().endMs))
        if (applied == 0L) return this
        return copy(notes = notes.map { it.copy(startMs = it.startMs + applied, endMs = it.endMs + applied) })
    }

    private fun replace(index: Int, note: PitchNote): PitchNoteSheet =
        copy(notes = notes.toMutableList().apply { set(index, note) })
}
