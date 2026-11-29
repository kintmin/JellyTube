package com.kintmin.domain.audio_media.model

/** 이미 받은 곡이 지금 담긴 자리. */
sealed interface OwnedAudioMediaPlace {
    /** 비밀모드가 꺼져 있어 어느 비밀 플레이리스트인지 내놓지 않는다. */
    data object Secret : OwnedAudioMediaPlace

    /** 받을 곳이 맨 앞이고 나머지는 목록 순서다. '전체' 와 '비밀 전체' 는 들지 않는다. */
    data class Playlists(val names: List<String>) : OwnedAudioMediaPlace
}
