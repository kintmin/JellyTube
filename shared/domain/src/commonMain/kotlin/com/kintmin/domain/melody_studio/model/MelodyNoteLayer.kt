package com.kintmin.domain.melody_studio.model

data class MelodyNoteLayer(
    val patch: ChipPatch,
    val notes: List<MelodyNote>,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
)
