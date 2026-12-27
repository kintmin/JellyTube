package com.kintmin.presentation.port.playback

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.presentation.port.background_work.WorkResultNotice

/** 저장에 성공한 뒤의 처리. 돌려준 알림을 띄우면 된다. */
fun PlaybackController.completeMelodySave(audioMedia: AudioMedia, isReplaced: Boolean): WorkResultNotice.MelodySave {
    if (!isReplaced) return WorkResultNotice.MelodySave.NewMediaSuccess(audioMedia.name, audioMedia.id)

    tryReplaceMediaItem(mediaId = audioMedia.id, mediaItem = audioMedia.toMediaControlData())
    return WorkResultNotice.MelodySave.ReplaceSuccess(audioMedia.name, audioMedia.id)
}
