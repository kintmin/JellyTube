package com.kintmin.domain.melody_studio.model

data class MelodyNoteLayer(
    val instrument: MelodyInstrument,
    val notes: List<MelodyNote> = emptyList(),
    override val volume: Float = 1f,
    override val isMuted: Boolean = false,
) : MelodyLayer {
    override val hasSound: Boolean get() = notes.isNotEmpty()
}
