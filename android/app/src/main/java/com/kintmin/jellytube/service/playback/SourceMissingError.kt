package com.kintmin.jellytube.service.playback

import androidx.media3.common.PlaybackException

/** 기기 원본이 지워졌거나 권한을 잃었을 때 나는 오류. 이 곡만 넘기면 다음 곡은 재생된다. */
private val SOURCE_MISSING_ERROR_CODES = setOf(
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
)

/**
 * Media3 의 ContentDataSource 는 IOException 만 코드로 바꾼다. 음원 권한을 잃어 나는 SecurityException 은
 * IO_NO_PERMISSION 이 아니라 IO_UNSPECIFIED 로 와서 원인으로만 알아볼 수 있다.
 */
internal fun isSourceMissing(errorCode: Int, cause: Throwable?): Boolean =
    errorCode in SOURCE_MISSING_ERROR_CODES || generateSequence(cause) { it.cause }.any { it is SecurityException }

/** 원본이 끊긴 곡으로 적을 곡. 편집본(앱 파일)을 열지 못한 것은 기기 원본이 끊긴 것이 아니다. */
internal fun unavailableAudioMediaId(mediaId: String?, sourceUri: String?): Int? =
    mediaId?.toIntOrNull()?.takeIf { sourceUri?.startsWith("content://") == true }
