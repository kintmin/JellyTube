package com.kintmin.domain.melody_studio.model

import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT

/** 프로젝트에 담기는 내용 전부. [beatsPerBar] 는 [BEATS_PER_BAR_OPTIONS] 가운데 하나다. */
data class MelodyScore(
    val bpm: Int = DEFAULT_BPM,
    val beatsPerBar: Int = DEFAULT_BEATS_PER_BAR,
    val layers: List<MelodyLayer> = emptyList(),
    val chordSections: List<ChordSection> = emptyList(),
) {
    val ticksPerBar: Int get() = TICKS_PER_BEAT * beatsPerBar

    val endMs: Long
        get() = layers.maxOfOrNull { layer ->
            when (layer) {
                is MelodyNoteLayer -> msOf(layer.notes.maxOfOrNull { it.endTick } ?: 0)
                is MelodyAudioLayer -> if (layer.hasSound) layer.timeline.endMs else 0
            }
        } ?: 0

    /** 저장해도 들릴 것이 없다. */
    val isSilent: Boolean get() = layers.all { it.isMuted || it.volume == 0f || !it.hasSound }

    val materials: Set<MelodyMaterial>
        get() = layers.filterIsInstance<MelodyAudioLayer>().map { it.material }.toSet()

    fun msOf(tick: Int): Long = tick * 60_000L / (bpm * TICKS_PER_BEAT)

    fun tickAt(ms: Long): Int = (ms * bpm * TICKS_PER_BEAT / 60_000L).toInt()

    /** 앞부분만 들려줄 때 쓴다. 멈추는 때가 조금 늦어도 뒤의 음이 새어 나오지 않는다. */
    fun withoutNotesFrom(tick: Int): MelodyScore = copy(
        layers = layers.map { layer ->
            if (layer is MelodyNoteLayer) layer.copy(notes = layer.notes.filter { it.startTick < tick }) else layer
        },
    )

    companion object {
        const val DEFAULT_BPM = 120
        const val MAX_LAYER_COUNT = 8
        const val DEFAULT_BEATS_PER_BAR = 4
        val BEATS_PER_BAR_OPTIONS = listOf(DEFAULT_BEATS_PER_BAR, 3)
        val BPM_RANGE = 40..240
    }
}
