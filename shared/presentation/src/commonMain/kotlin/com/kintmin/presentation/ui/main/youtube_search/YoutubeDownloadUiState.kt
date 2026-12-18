package com.kintmin.presentation.ui.main.youtube_search

data class YoutubeDownloadUiState(
    val currentUrl: String,
    val pendingSecretRelease: PendingSecretRelease? = null,
)

data class PendingSecretRelease(
    val url: String,
    val playlistId: Int,
    val audioMediaName: String,
    val secretPlaylistNames: List<String>,
    val targetPlaylistName: String,
)
