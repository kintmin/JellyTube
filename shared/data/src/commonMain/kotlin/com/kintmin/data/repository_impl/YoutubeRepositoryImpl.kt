package com.kintmin.data.repository_impl

import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSource
import com.kintmin.data.remote.youtube.extract.toDomain
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.youtube.model.YoutubePlaylist
import com.kintmin.domain.youtube.repository.YoutubeRepository
import com.kintmin.domain.youtube.rule.YoutubeUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

internal class YoutubeRepositoryImpl(
    private val youtubePlaylistDataSource: YoutubePlaylistDataSource,
) : YoutubeRepository {

    override suspend fun fetchYoutubePlaylist(playlistUrl: String): Result<YoutubePlaylist> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val playlistId = YoutubeUrl.playlistIdOf(playlistUrl) ?: error("Not a playlist URL: $playlistUrl")
                youtubePlaylistDataSource.fetchPlaylist(playlistId).getOrThrow().toDomain()
            }
        }
}
