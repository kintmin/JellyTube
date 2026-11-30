package com.kintmin.domain.audio_track.model

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.playlist.model.Playlist

/** 곡과 그것이 담긴 플레이리스트. 플레이리스트를 보지 않는 자리는 [AudioTrackAggregate] 다. */
data class PlaylistTrackAggregate(
    val audioMedia: AudioMedia,
    val playlist: Playlist,
    val audioTrack: AudioTrack,
)
