package com.kintmin.presentation.ui.main.youtube_search

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface YoutubeDownloadIntent {
    data class OnClickDownload(val url: String, val playlistId: Int): YoutubeDownloadIntent
    data class OnChangeUrl(val url: String): YoutubeDownloadIntent
    data class OnShowToast(val message: String): YoutubeDownloadIntent
    data object OnClickYoutubeHome : YoutubeDownloadIntent, ThrottledIntent
    data object OnConfirmSecretRelease : YoutubeDownloadIntent
    data object OnDismissSecretRelease : YoutubeDownloadIntent
}
