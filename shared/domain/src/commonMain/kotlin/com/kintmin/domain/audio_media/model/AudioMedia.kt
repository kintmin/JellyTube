package com.kintmin.domain.audio_media.model

import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class AudioMedia(
    val id: Int,
    val source: String,
    val name: String,
    val artist: String,
    val description: String,
    /** 원본 길이. 편집본이 있어도 바뀌지 않는다(가사 검색의 길이 매칭이 이 값을 쓴다). */
    val audioDuration: Duration?,
    /** 원본 파일 경로. 편집본이 있어도 바뀌지 않는다. [isExternalAudio] 면 Android content URI 다. */
    val audioFileFullPath: String,
    /** 그 자리에서 읽는 원본의 파일 이름(확장자 포함). URI 에는 확장자가 없다. */
    val externalAudioFileName: String? = null,
    /** 받아 온 썸네일 경로(정본). 사용자가 바꿔도 지워지지 않는다. */
    val imageFileFullPath: String?,
    /** 사용자가 고른 썸네일 경로. null이면 정본을 쓴다. */
    val customImageFileFullPath: String? = null,
    val lyricFileFullPath: String? = null,
    val tjKaraokeNumber: String? = null,
    /** 편집본 경로. null이면 편집본이 없다. */
    val editedAudioFileFullPath: String? = null,
    /** 편집본 길이. [editedAudioFileFullPath]와 항상 같이 채워진다. */
    val editedAudioDuration: Duration? = null,
    val createdTime: LocalDateTime,
    val lyricsEditedTime: LocalDateTime? = null,
    val audioEditedTime: LocalDateTime? = null,
) {

    /** 기기에 있던 음원을 앱으로 들이지 않고 그 자리에서 읽는 곡. */
    val isExternalAudio: Boolean get() = externalAudioFileName != null

    /** 재생·내보내기에 쓸 경로. 편집본이 있으면 편집본, 없으면 원본. */
    val playbackFileFullPath: String get() = editedAudioFileFullPath ?: audioFileFullPath

    /** 재생하는 것이 그 자리에서 읽는 원본이다. 편집본은 앱이 만든 파일이다. */
    val playsExternalAudio: Boolean get() = isExternalAudio && editedAudioFileFullPath == null

    /** 화면에 그릴 썸네일 경로. 고른 것이 있으면 그것, 없으면 정본. */
    val displayImageFileFullPath: String? get() = customImageFileFullPath ?: imageFileFullPath

    /** 재생·화면 표시에 쓸 길이. 편집본이 있으면 편집본, 없으면 원본. */
    val playbackDuration: Duration? get() = editedAudioDuration ?: audioDuration

    /** 길이를 모르면(null) 막지 않는다 — 길면 시스템이 등록을 거부한다. */
    val fitsRingtoneLength: Boolean get() = playbackDuration?.let { it < RINGTONE_MAX_DURATION } ?: true

    /** 길이를 모르면(null) 막는다 — 끝을 모르면 끝날 때까지 기다릴 수 없다. */
    val fitsSleepTimerAnnouncement: Boolean get() = playbackDuration != null

    companion object {

        /** iOS 가 벨소리로 받는 길이의 상한. 이 값 **미만**만 등록된다. */
        val RINGTONE_MAX_DURATION: Duration = 30.seconds
    }
}
