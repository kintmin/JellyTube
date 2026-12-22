package com.kintmin.domain.melody_studio.model

data class MelodyNoteLayer(
    val instrument: MelodyInstrument,
    val notes: List<MelodyNote> = emptyList(),
    val volume: Float = 1f,
    val isMuted: Boolean = false,
)
