package com.kintmin.data.data_migration

import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationDownloadSettings
import com.kintmin.domain.data_migration.model.MigrationEditProject
import com.kintmin.domain.data_migration.model.MigrationKaraokePitch
import com.kintmin.domain.data_migration.model.MigrationExport
import com.kintmin.domain.data_migration.model.MigrationFile
import com.kintmin.domain.data_migration.model.MigrationFileEntry
import com.kintmin.domain.data_migration.model.MigrationFileKind
import com.kintmin.domain.data_migration.model.MigrationListenEvent
import com.kintmin.domain.data_migration.model.MigrationPlaylist
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationStep
import com.kintmin.domain.data_migration.model.MigrationThumbnailEdit
import com.kintmin.domain.data_migration.model.MigrationTrack
import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.fileshare.MigrationAudioMediaDto
import com.kintmin.fileshare.MigrationDownloadSettingsDto
import com.kintmin.fileshare.MigrationEditProjectDto
import com.kintmin.fileshare.MigrationKaraokePitchDto
import com.kintmin.fileshare.MigrationFileDto
import com.kintmin.fileshare.MigrationListenEventDto
import com.kintmin.fileshare.MigrationManifestDto
import com.kintmin.fileshare.MigrationPlaylistDto
import com.kintmin.fileshare.MigrationSnapshotDto
import com.kintmin.fileshare.MigrationStepDto
import com.kintmin.fileshare.MigrationThumbnailEditDto
import com.kintmin.fileshare.MigrationTrackDto

fun MigrationExport.toManifestDto() = MigrationManifestDto(
    formatVersion = FileShareConstants.MIGRATION_FORMAT_VERSION,
    snapshot = snapshot.toDto(),
    files = files.map { MigrationFileDto(kind = it.file.kind.name, name = it.file.name, size = it.size) },
    downloadSettings = downloadSettings?.let { MigrationDownloadSettingsDto(it.shouldInsertAtTop, it.playlistId) },
    isDeviceMove = isDeviceMove,
)

/** 모르는 종류의 파일은 버린다. 그 파일을 가리키는 값은 받지 못한 것으로 친다. */
fun MigrationManifestDto.toExport() = MigrationExport(
    snapshot = snapshot.toDomain(),
    files = files.mapNotNull { dto ->
        val kind = runCatching { MigrationFileKind.valueOf(dto.kind) }.getOrNull() ?: return@mapNotNull null
        MigrationFileEntry(MigrationFile(kind, dto.name), dto.size)
    },
    downloadSettings = downloadSettings?.let { MigrationDownloadSettings(it.shouldInsertAtTop, it.playlistId) },
    isDeviceMove = isDeviceMove,
)

fun MigrationSnapshot.toDto() = MigrationSnapshotDto(
    audioMedias = audioMedias.map { it.toDto() },
    playlists = playlists.map { it.toDto() },
    tracks = tracks.map { MigrationTrackDto(it.playlistId, it.audioMediaId, it.sequence, it.createdTimeMillis) },
    editProjects = editProjects.map { MigrationEditProjectDto(it.audioMediaId, it.timelineJson) },
    steps = steps.map { MigrationStepDto(it.createdTimeMillis, it.stepSensor, it.timeZoneId) },
    audioMediaThumbnailEdits = audioMediaThumbnailEdits.map { it.toDto() },
    playlistThumbnailEdits = playlistThumbnailEdits.map { it.toDto() },
    karaokePitches = karaokePitches.map { MigrationKaraokePitchDto(it.audioMediaId, it.notesJson) },
    listenEvents = listenEvents.map {
        MigrationListenEventDto(
            startedAtMillis = it.startedAtMillis,
            audioMediaId = it.audioMediaId,
            playlistId = it.playlistId,
            listenedMillis = it.listenedMillis,
            startReason = it.startReason.name,
            isSecret = it.isSecret,
        )
    },
)

fun MigrationSnapshotDto.toDomain() = MigrationSnapshot(
    audioMedias = audioMedias.map { it.toDomain() },
    playlists = playlists.map { it.toDomain() },
    tracks = tracks.map { MigrationTrack(it.playlistId, it.audioMediaId, it.sequence, it.createdTimeMillis) },
    editProjects = editProjects.map { MigrationEditProject(it.audioMediaId, it.timelineJson) },
    steps = steps.map { MigrationStep(it.createdTimeMillis, it.stepSensor, it.timeZoneId) },
    audioMediaThumbnailEdits = audioMediaThumbnailEdits.map { it.toDomain() },
    playlistThumbnailEdits = playlistThumbnailEdits.map { it.toDomain() },
    karaokePitches = karaokePitches.map { MigrationKaraokePitch(it.audioMediaId, it.notesJson) },
    listenEvents = listenEvents.map {
        MigrationListenEvent(
            startedAtMillis = it.startedAtMillis,
            audioMediaId = it.audioMediaId,
            playlistId = it.playlistId,
            listenedMillis = it.listenedMillis,
            startReason = it.startReason.toListenStartReason(),
            isSecret = it.isSecret,
        )
    },
)

/** 모르는 값은 버리지 않고 가장 흔한 것으로 읽는다. 기록 자체(횟수·시간)가 더 중하다. */
internal fun String.toListenStartReason(): ListenStartReason =
    runCatching { ListenStartReason.valueOf(this) }.getOrDefault(ListenStartReason.USER_SELECTED)

private fun MigrationThumbnailEdit.toDto() = MigrationThumbnailEditDto(
    targetId = targetId,
    documentJson = documentJson,
    imageFileNames = imageFileNames,
)

private fun MigrationThumbnailEditDto.toDomain() = MigrationThumbnailEdit(
    targetId = targetId,
    documentJson = documentJson,
    imageFileNames = imageFileNames,
)

private fun MigrationAudioMedia.toDto() = MigrationAudioMediaDto(
    id = id,
    source = source,
    name = name,
    artist = artist,
    description = description,
    rawAudioDurationSeconds = rawAudioDurationSeconds,
    audioFileName = audioFileName,
    imageFileName = imageFileName,
    lyricFileName = lyricFileName,
    tjKaraokeNumber = tjKaraokeNumber,
    editedAudioFileName = editedAudioFileName,
    editedAudioDurationSeconds = editedAudioDurationSeconds,
    createdTimeMillis = createdTimeMillis,
    lyricsEditedTimeMillis = lyricsEditedTimeMillis,
    audioEditedTimeMillis = audioEditedTimeMillis,
)

private fun MigrationAudioMediaDto.toDomain() = MigrationAudioMedia(
    id = id,
    source = source,
    name = name,
    artist = artist,
    description = description,
    rawAudioDurationSeconds = rawAudioDurationSeconds,
    audioFileName = audioFileName,
    imageFileName = imageFileName,
    lyricFileName = lyricFileName,
    tjKaraokeNumber = tjKaraokeNumber,
    editedAudioFileName = editedAudioFileName,
    editedAudioDurationSeconds = editedAudioDurationSeconds,
    createdTimeMillis = createdTimeMillis,
    lyricsEditedTimeMillis = lyricsEditedTimeMillis,
    audioEditedTimeMillis = audioEditedTimeMillis,
)

private fun MigrationPlaylist.toDto() = MigrationPlaylistDto(
    id = id,
    name = name,
    description = description,
    customImageFileName = customImageFileName,
    sequence = sequence,
    type = type.name,
    createdTimeMillis = createdTimeMillis,
)

private fun MigrationPlaylistDto.toDomain() = MigrationPlaylist(
    id = id,
    name = name,
    description = description,
    customImageFileName = customImageFileName,
    sequence = sequence,
    type = runCatching { PlaylistType.valueOf(type) }.getOrDefault(PlaylistType.USER),
    createdTimeMillis = createdTimeMillis,
)
