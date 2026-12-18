package com.kintmin.presentation.ui.playlist_detail.header

import com.kintmin.domain.playlist.model.PlaylistType

data class PlaylistDetailHeaderUiState(
    val id: Int,
    val imageFileFullPath: String?,
    val name: String,
    val description: String,
    val trackCountText: String,
    val playTimeText: String,
    val isRepeating: Boolean,
    val isShuffling: Boolean,
    val isBasePlaylist: Boolean = false,
    // `isBasePlaylist` 와 같은 값이 아니다 — `PlaylistType.isAutoManaged` 를 보라.
    val canRemoveTrack: Boolean = false,
    /** 곡을 뺄 때 어디로 가는지 달라진다 — 비밀에서 빠지면 드러나는 곳으로 간다. */
    val isSecretPlaylist: Boolean = false,
    val hasTracks: Boolean = false,
    val type: PlaylistType? = null,
) {
    companion object {
        fun getMock(id: Int = 0): PlaylistDetailHeaderUiState {
            return PlaylistDetailHeaderUiState(
                id = id,
                imageFileFullPath = null,
                name = "새로운 플레이리스트",
                trackCountText = "123곡",
                playTimeText = "4시간 38분",
                description = "설명은 최대 100자 설명은 최대 100자 설명은 최대 100자 설명은 최대 100자 ",
                isRepeating = true,
                isShuffling = false,
                canRemoveTrack = true,
                hasTracks = true,
            )
        }
    }
}
