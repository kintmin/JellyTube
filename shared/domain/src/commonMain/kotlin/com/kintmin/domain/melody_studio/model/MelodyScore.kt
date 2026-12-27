package com.kintmin.domain.melody_studio.model

import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT

/** 프로젝트에 담기는 내용 전부. [beatsPerBar] 는 한 마디를 몇으로 세는가로, [BEATS_PER_BAR_OPTIONS] 가운데 하나다. */
data class MelodyScore(
    val bpm: Int = DEFAULT_BPM,
    val beatsPerBar: Int = DEFAULT_BEATS_PER_BAR,
    val layers: List<MelodyLayer> = emptyList(),
    val chordSections: List<ChordSection> = emptyList(),
) {
    val ticksPerBar: Int get() = ticksPerBarOf(beatsPerBar)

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

    inline fun mapMaterials(transform: (MelodyMaterial) -> MelodyMaterial): MelodyScore =
        copy(layers = layers.map { if (it is MelodyAudioLayer) it.copy(material = transform(it.material)) else it })

    /** [tick] 이 든 [grid] 칸. 마디마다 처음부터 센다. 7/8 의 마디는 4분음표로 나누어떨어지지 않아 마지막 칸이 짧다. */
    fun gridCellAt(tick: Int, grid: Int): IntRange {
        val bar = tick / ticksPerBar * ticksPerBar
        val start = bar + (tick - bar) / grid * grid
        return start until minOf(start + grid, bar + ticksPerBar)
    }

    /** [tick] 동안 세는 박의 수. */
    fun beatsIn(tick: Int): Double = tick.toDouble() * beatsPerBar / ticksPerBar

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
        val BEATS_PER_BAR_OPTIONS = listOf(3, DEFAULT_BEATS_PER_BAR, 5, 7)

        /** 일곱은 8분음표로 세고(7/8) 나머지는 4분음표로 센다. */
        fun ticksPerBarOf(beatsPerBar: Int): Int = beatsPerBar * if (beatsPerBar == 7) TICKS_PER_BEAT / 2 else TICKS_PER_BEAT
        val BPM_RANGE = 40..240
    }
}
