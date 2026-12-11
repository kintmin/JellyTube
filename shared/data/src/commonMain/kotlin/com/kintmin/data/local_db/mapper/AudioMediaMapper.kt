package com.kintmin.data.local_db.mapper

import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.extension.toLocalDateTime
import kotlin.time.Duration.Companion.seconds

internal fun AudioMediaEntity.toDomain(fileManager: FileManager) = runCatching {
    AudioMedia(
        id = id,
        source = source,
        name = name,
        artist = artist,
        description = description,
        audioDuration = rawAudioDurationSeconds?.seconds,
        audioFileFullPath = externalAudioUri
            ?: fileManager.getAudioFileFullPath(fileNameWithExt = checkNotNull(audioFileNameWithExt)).getOrThrow(),
        externalAudioFileName = externalAudioFileName,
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
    )
}
