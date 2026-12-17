package com.kintmin.domain.playlist.usecase

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** 비밀 곡은 세지 않는다. 비밀 곡만 있을 때 안내가 사라지면 비밀 곡이 있다는 것이 드러난다. */
class FetchLibraryEmptyFlowUseCase(
    private val playlistRepository: PlaylistRepository,
) {
    operator fun invoke(): Flow<Boolean> = playlistRepository.getGeneralPlaylistFlow()
        .map { playlists ->
            // '전체' 가 아직 없으면 읽기 전이다. 그때는 비었다고 하지 않는다.
            val total = playlists.firstOrNull { it.type == PlaylistType.TOTAL }
            total != null && total.audioMediaCount == 0
        }
        .distinctUntilChanged()
}
