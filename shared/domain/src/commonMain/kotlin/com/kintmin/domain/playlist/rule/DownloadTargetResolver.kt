package com.kintmin.domain.playlist.rule

import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType

/** [visiblePlaylists] 는 지금 보이는 것이어야 한다 — 비밀모드가 꺼져 있으면 비밀 플레이리스트가 빠진 목록. */
fun resolveDownloadTarget(savedId: Int?, visiblePlaylists: List<Playlist>): DownloadTargetPlaylists {
    val selectable = visiblePlaylists.filter { it.type.canBeDownloadTarget }
    val targetId = selectable.firstOrNull { it.id == savedId }?.id
        ?: selectable.firstOrNull { it.type == PlaylistType.UNCATEGORIZED }?.id
    return DownloadTargetPlaylists(targetId, selectable)
}
