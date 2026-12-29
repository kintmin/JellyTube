package com.kintmin.domain.device_transfer.model

import com.kintmin.domain.audio_media.model.DownloadFailureCause

data class MigrationFailure(
    /** 곡의 이름. 얹은 음원 때문이면 프로젝트의 이름이다. */
    val audioMediaName: String,
    val reason: MigrationFailureReason,
    /** 원본에서 다시 받지 못했을 때만 있다. */
    val downloadCause: DownloadFailureCause? = null,
) {
    /** 형식이나 출처 때문에 안 된 것은 다시 해도 같다. */
    val isRetryable: Boolean
        get() = when (reason) {
            MigrationFailureReason.REDOWNLOAD_FAILED -> downloadCause?.isRetryable ?: true
            MigrationFailureReason.TRANSFER_FAILED,
            MigrationFailureReason.MELODY_MATERIAL_TRANSFER_FAILED,
            -> true
            MigrationFailureReason.MISSING_ON_SENDER,
            MigrationFailureReason.MELODY_MATERIAL_MISSING_ON_SENDER,
            MigrationFailureReason.MELODY_SONG_DISCONNECTED,
            MigrationFailureReason.UNSUPPORTED_FORMAT,
            MigrationFailureReason.NOT_RESTORABLE,
            MigrationFailureReason.DEVICE_AUDIO_NOT_FOUND,
            -> false
        }
}
