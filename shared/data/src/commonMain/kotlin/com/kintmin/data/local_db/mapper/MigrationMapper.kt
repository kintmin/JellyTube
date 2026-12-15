package com.kintmin.data.local_db.mapper

import com.kintmin.data.local_db.model.AudioEditProjectEntity
import com.kintmin.data.local_db.model.KaraokePitchEntity
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.data_migration.DeviceAudioTransferName
import com.kintmin.data.data_migration.toListenStartReason
import com.kintmin.data.local_db.model.ListenEventEntity
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_db.model.PlaylistTrackEntity
import com.kintmin.data.local_db.model.StepEntity
import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationEditProject
import com.kintmin.domain.data_migration.model.MigrationKaraokePitch
import com.kintmin.domain.data_migration.model.MigrationListenEvent
import com.kintmin.domain.data_migration.model.MigrationPlaylist
import com.kintmin.domain.data_migration.model.MigrationStep
import com.kintmin.domain.data_migration.model.MigrationTrack
import com.kintmin.domain.playlist.model.PlaylistType

internal fun AudioMediaEntity.toMigration() = MigrationAudioMedia(
    id = id,
    source = source,
    name = name,
    artist = artist,
    description = description,
    rawAudioDurationSeconds = rawAudioDurationSeconds,
    audioFileName = audioFileNameWithExt
        ?: DeviceAudioTransferName.build(
            sha256 = checkNotNull(deviceAudioSha256) { "원본 해시가 없는 곡: id=$id" },
            uri = checkNotNull(deviceAudioUri) { "원본이 없는 곡: id=$id" },
        ),
    // 이전은 보이던 썸네일 하나만 옮긴다. 받는 기기에서는 그것이 정본이 되어 되돌릴 자리가 없다.
    imageFileName = customImageFileNameWithExt ?: imageFileNameWithExt,
    lyricFileName = lyricFileNameWithExt,
    tjKaraokeNumber = tjKaraokeNumber,
    editedAudioFileName = editedAudioFileNameWithExt,
    editedAudioDurationSeconds = editedAudioDurationSeconds,
    createdTimeMillis = rawCreatedTime,
    lyricsEditedTimeMillis = lyricsEditedTime,
    audioEditedTimeMillis = audioEditedTime,
)

internal fun PlaylistEntity.toMigration() = MigrationPlaylist(
    id = id,
    name = name,
    description = description,
    customImageFileName = imageFileNameWithExt.takeIf { isCustomImage },
    sequence = sequence,
    type = runCatching { PlaylistType.valueOf(type) }.getOrDefault(PlaylistType.USER),
    createdTimeMillis = rawCreatedTime,
)

internal fun PlaylistTrackEntity.toMigration() = MigrationTrack(
    playlistId = playlistId,
    audioMediaId = audioMediaId,
    sequence = sequence,
    createdTimeMillis = rawCreatedTime,
)

internal fun ListenEventEntity.toMigration() = MigrationListenEvent(
    startedAtMillis = startedAt,
    audioMediaId = audioMediaId,
    playlistId = playlistId,
    listenedMillis = listenedMs,
    startReason = startReason.toListenStartReason(),
    isSecret = isSecret,
)

internal fun AudioEditProjectEntity.toMigration() = MigrationEditProject(
    audioMediaId = audioMediaId,
    timelineJson = timelineJson,
)

internal fun KaraokePitchEntity.toMigration() = MigrationKaraokePitch(
    audioMediaId = audioMediaId,
    notesJson = notesJson,
)

internal fun StepEntity.toMigration() = MigrationStep(
    createdTimeMillis = rawCreatedTime,
    stepSensor = stepSensor,
)
