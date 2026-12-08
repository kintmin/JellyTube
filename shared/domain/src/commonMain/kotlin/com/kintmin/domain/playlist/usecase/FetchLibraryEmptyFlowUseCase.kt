package com.kintmin.domain.playlist.usecase

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** 비밀 곡도 보관함의 곡이다. 비밀모드가 꺼져 있어도 센다. */
class FetchLibraryEmptyFlowUseCase(
    private val playlistRepository: PlaylistRepository,
) {
    operator fun invoke(): Flow<Boolean> = playlistRepository.getAllPlaylistFlow()
        .map { playlists ->
            val totals = playlists.filter { it.type == PlaylistType.TOTAL || it.type == PlaylistType.SECRET_TOTAL }
            // 시스템 재생목록이 아직 없으면 읽기 전이다. 그때는 비었다고 하지 않는다.
            totals.isNotEmpty() && totals.all { it.audioMediaCount == 0 }
        }
        .distinctUntilChanged()
}
