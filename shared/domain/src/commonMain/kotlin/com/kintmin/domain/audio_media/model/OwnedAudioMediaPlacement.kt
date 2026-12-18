package com.kintmin.domain.audio_media.model

sealed interface OwnedAudioMediaPlacement {
    data class Added(
        val playlistName: String,
        val isReleasedFromSecret: Boolean,
        val isUnlinkedFromOpenPlaylists: Boolean,
    ) : OwnedAudioMediaPlacement

    data class AlreadyInTarget(val playlistName: String) : OwnedAudioMediaPlacement

    /** '미분류' 로 받으려 했는데 이미 내 플레이리스트에 있다. */
    data class AlreadyClassified(val playlistNames: List<String>) : OwnedAudioMediaPlacement

    data class NeedsSecretRelease(
        val audioMediaName: String,
        val secretPlaylistNames: List<String>,
        val targetPlaylistName: String,
    ) : OwnedAudioMediaPlacement

    /** 담으면 드러난 플레이리스트에서 모두 빠진다. */
    data class NeedsSecretMove(
        val audioMediaName: String,
        val targetPlaylistName: String,
    ) : OwnedAudioMediaPlacement

    /** 비밀모드가 꺼져 있어 비밀 곡을 건드릴 수 없다. */
    data object SecretLocked : OwnedAudioMediaPlacement
}
