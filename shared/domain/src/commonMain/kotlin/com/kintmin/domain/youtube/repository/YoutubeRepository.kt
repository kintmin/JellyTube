package com.kintmin.domain.youtube.repository

import com.kintmin.domain.youtube.model.YoutubePlaylist

interface YoutubeRepository {
    suspend fun fetchYoutubePlaylist(playlistUrl: String): Result<YoutubePlaylist>
}
