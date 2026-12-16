package com.kintmin.domain.secret_mode.rule

import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType

/**
 * [linkedTypes] 는 그 곡이 담긴 플레이리스트의 종류다. 비밀 곡은 드러난 플레이리스트에 함께 있을 수
 * 없어 비밀 플레이리스트에만 담는다 — 드러난 곳으로 옮기려면 비밀에서 먼저 뺀다.
 */
fun List<Playlist>.addableTargetsFor(linkedTypes: Collection<PlaylistType>): List<Playlist> =
    if (PlaylistType.SECRET_TOTAL in linkedTypes) filter { it.type.isSecret } else this
