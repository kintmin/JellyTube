package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class PlaylistItemUiState(
    val id: Int,
    val imageFileFullPath: String?,
    val name: String,
    val description: String,
    val playlistDuration: Duration,
    val audioMediaCount: Int,
    val sequence: Int,
    val type: PlaylistType,
    val isDownloadTarget: Boolean = false,
) {
    val isBasePlaylist: Boolean get() = type.isSystem
    // 노래방 연동은 번호를 붙여 본 사람만 쓴다. 해외 사용자에게는 뜻이 없는 줄이라 비어 있으면 감춘다.
    val isHiddenInLibrary: Boolean get() = type == PlaylistType.KARAOKE && audioMediaCount == 0
    val summaryString: String get() = "${audioMediaCount}곡 · ${playlistDuration.to_hh_colon_mm_colon_ss()}"
    val countString: String get() = if (audioMediaCount == 0) "비어 있음" else "${audioMediaCount}곡"

    companion object {
        fun getMock(id: Int = 0, type: PlaylistType = PlaylistType.USER): PlaylistItemUiState {
            return PlaylistItemUiState(
                id = id,
                imageFileFullPath = null,
                name = "새로운 플레이리스트",
                playlistDuration = 12000.seconds,
                audioMediaCount = 999,
                description = "",
                sequence = id,
                type = type,
            )
        }

        fun getMockList() = List(5) { index -> getMock(index) }
    }
}

fun Playlist.toUiModel(isDownloadTarget: Boolean = false) = PlaylistItemUiState(
    id = id,
    imageFileFullPath = imageFileFullPath,
    name = name,
    description = description,
    audioMediaCount = audioMediaCount,
    playlistDuration = playTimeDuration,
    sequence = sequence,
    type = type,
    isDownloadTarget = isDownloadTarget,
)
