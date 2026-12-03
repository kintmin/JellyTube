package com.kintmin.data.network.data_source

import com.kintmin.data.youtube.model.YoutubePlaylistDto

internal interface YoutubePlaylistDataSource {
    /** 영상은 열지 않고 재생목록 페이지만 읽는다. */
    suspend fun fetchPlaylist(playlistId: String): Result<YoutubePlaylistDto>
}
