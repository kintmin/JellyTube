package com.kintmin.domain.audio_track.model

import com.kintmin.domain.audio_media.model.AudioMedia

/** 플레이리스트에 담긴 곡 하나. 담긴 플레이리스트까지 보는 자리는 [PlaylistTrackAggregate] 다. */
data class AudioTrackAggregate(
    val audioMedia: AudioMedia,
    val audioTrack: AudioTrack,
)
