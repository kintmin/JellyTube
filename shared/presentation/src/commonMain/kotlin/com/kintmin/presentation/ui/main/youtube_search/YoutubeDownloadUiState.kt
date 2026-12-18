package com.kintmin.presentation.ui.main.youtube_search

data class YoutubeDownloadUiState(
    val currentUrl: String,
    val pendingSecretChange: PendingSecretChange? = null,
)

/** 이미 있는 곡을 비밀과 드러난 곳 사이로 옮기기 전에 묻는 것. */
sealed interface PendingSecretChange {
    val url: String
    val playlistId: Int
    val audioMediaName: String
    val targetPlaylistName: String

    data class Release(
        override val url: String,
        override val playlistId: Int,
        override val audioMediaName: String,
        val secretPlaylistNames: List<String>,
        override val targetPlaylistName: String,
    ) : PendingSecretChange

    data class Move(
        override val url: String,
        override val playlistId: Int,
        override val audioMediaName: String,
        override val targetPlaylistName: String,
    ) : PendingSecretChange
}
