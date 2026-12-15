package com.kintmin.data.repository_impl

import com.kintmin.data.remote.karaoke.KaraokeDataSource
import com.kintmin.data.remote.karaoke.KaraokeSongDto
import com.kintmin.domain.karaoke_number.model.KaraokeSong
import com.kintmin.domain.karaoke_number.repository.KaraokeNumberRepository

internal class KaraokeNumberRepositoryImpl(
    private val karaokeDataSource: KaraokeDataSource,
) : KaraokeNumberRepository {

    override suspend fun searchBySongTitle(title: String): Result<List<KaraokeSong>> =
        karaokeDataSource.searchBySongTitle(title).map { list -> list.map { it.toDomain() } }
}

private fun KaraokeSongDto.toDomain() = KaraokeSong(
    number = no,
    title = title.orEmpty(),
    singer = singer.orEmpty(),
)
