package com.kintmin.domain.audio_media.model

sealed interface DeviceAudioRegistration {
    data class Added(val added: AddedAudioMedia) : DeviceAudioRegistration

    /** 같은 내용의 곡이 원본을 잃어 있었고, 이 파일을 가리키도록 다시 이었다. */
    data class Relinked(val relinked: AudioMedia) : DeviceAudioRegistration

    data object AlreadyExists : DeviceAudioRegistration
}
