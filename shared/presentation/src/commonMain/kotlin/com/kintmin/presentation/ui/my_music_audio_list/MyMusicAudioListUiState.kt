package com.kintmin.presentation.ui.my_music_audio_list

import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import kotlinx.datetime.LocalDate

data class MyMusicAudioListUiState(
    val kind: ListenedAudioMediaKind,
    val isLoading: Boolean = true,
    val items: List<MyMusicAudioItemUiState> = emptyList(),
) {
    companion object {
        fun getMock(kind: ListenedAudioMediaKind = ListenedAudioMediaKind.TOP) = MyMusicAudioListUiState(
            kind = kind,
            isLoading = false,
            items = List(5) {
                MyMusicAudioItemUiState(
                    audioMediaId = it,
                    name = "곡 제목 ${it + 1}",
                    artist = "아티스트",
                    imageFileFullPath = null,
                    playCount = 20 - it * 3,
                    lastListenedDate = LocalDate(2026, 3, 2),
                )
            },
        )
    }
}

/** 들은 적이 없는 곡은 [playCount] 가 0 이고 [lastListenedDate] 가 없다. */
data class MyMusicAudioItemUiState(
    val audioMediaId: Int,
    val name: String,
    val artist: String,
    val imageFileFullPath: String?,
    val playCount: Int,
    val lastListenedDate: LocalDate?,
)
