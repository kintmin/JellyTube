package com.kintmin.data.remote.client.youtube.extract

import com.kintmin.data.remote.client.youtube.model.YoutubePlaylistDto

internal interface YoutubePlaylistDataSource {
    /** 영상은 열지 않고 재생목록 페이지만 읽는다. */
    suspend fun fetchPlaylist(playlistId: String): Result<YoutubePlaylistDto>
}
