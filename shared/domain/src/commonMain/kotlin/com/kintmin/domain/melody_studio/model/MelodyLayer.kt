package com.kintmin.domain.melody_studio.model

sealed interface MelodyLayer {
    val volume: Float
    val isMuted: Boolean
    val hasSound: Boolean
}
