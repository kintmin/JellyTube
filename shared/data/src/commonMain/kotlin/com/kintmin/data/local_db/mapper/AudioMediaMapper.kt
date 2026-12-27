package com.kintmin.data.local_db.mapper

import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.common.toLocalDateTime
import kotlin.time.Duration.Companion.seconds

internal fun AudioMediaEntity.toDomain(fileManager: FileManager) = runCatching {
    AudioMedia(
        id = id,
        source = source,
        name = name,
        artist = artist,
        description = description,
        audioDuration = rawAudioDurationSeconds?.seconds,
        audioFile = toAudioFile(fileManager),
        imageFileFullPath = imageFileNameWithExt?.let {
            fileManager.getImageFileFullPath(fileNameWithExt = it).getOrThrow()
        },
        customImageFileFullPath = customImageFileNameWithExt?.let {
            fileManager.getImageFileFullPath(fileNameWithExt = it).getOrThrow()
        },
        lyricFileFullPath = lyricFileNameWithExt?.let {
            fileManager.getLyricFileFullPath(fileNameWithExt = it).getOrThrow()
        },
        tjKaraokeNumber = tjKaraokeNumber,
        editedAudioFileFullPath = editedAudioFileNameWithExt?.let {
            fileManager.getAudioFileFullPath(fileNameWithExt = it).getOrThrow()
        },
        editedAudioDuration = editedAudioDurationSeconds?.seconds,
        createdTime = rawCreatedTime.toLocalDateTime(),
        lyricsEditedTime = lyricsEditedTime?.toLocalDateTime(),
        audioEditedTime = audioEditedTime?.toLocalDateTime(),
        thumbnailEditedTime = thumbnailEditedTime?.toLocalDateTime(),
        audioUnavailableTime = audioUnavailableTime?.toLocalDateTime(),
    )
}

/** 앱 파일명과 기기 URI 는 둘 중 하나만 채운다. Room 이 CHECK 를 지원하지 않아 여기서 지킨다. */
internal fun AudioMediaEntity.toAudioFile(fileManager: FileManager): AudioFile {
    val fileName = audioFileNameWithExt
    val uri = deviceAudioUri
    return when {
        fileName != null && uri == null -> AudioFile.App(fileManager.getAudioFileFullPath(fileName).getOrThrow())
        fileName == null && uri != null -> AudioFile.Device(uri)
        else -> error("원본 파일명과 기기 URI 중 정확히 하나만 있어야 합니다: id=$id")
    }
}
