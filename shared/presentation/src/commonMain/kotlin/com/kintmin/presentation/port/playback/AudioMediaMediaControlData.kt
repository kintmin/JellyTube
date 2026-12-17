package com.kintmin.presentation.port.playback

import com.kintmin.domain.audio_media.model.AudioMedia

fun AudioMedia.toMediaControlData() = MediaControlData(
    mediaId = id.toString(),
    mediaFileUri = playbackLocation,
    mediaTitle = name,
    mediaDescription = description,
    mediaArtist = artist,
    mediaDurationMs = playbackDuration?.inWholeMilliseconds ?: 0L,
    mediaArtworkFileUri = displayImageFileFullPath,
)
