package com.kintmin.data.file_share

import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationEarnedBadge
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationKaraokePitch
import com.kintmin.domain.device_transfer.model.MigrationListenEvent
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPassedTraining
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.listen_history.model.ListenStartReason
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.fileshare.MigrationAnsweredQuestionDto
import com.kintmin.fileshare.MigrationAudioMediaDto
import com.kintmin.fileshare.MigrationCustomPracticeDto
import com.kintmin.fileshare.MigrationDownloadSettingsDto
import com.kintmin.fileshare.MigrationEarnedBadgeDto
import com.kintmin.fileshare.MigrationEditProjectDto
import com.kintmin.fileshare.MigrationFileDto
import com.kintmin.fileshare.MigrationKaraokePitchDto
import com.kintmin.fileshare.MigrationListenEventDto
import com.kintmin.fileshare.MigrationManifestDto
import com.kintmin.fileshare.MigrationMelodyProjectDto
import com.kintmin.fileshare.MigrationPassedTrainingDto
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
    steps = steps.map { MigrationStepDto(it.createdTimeMillis, it.stepSensor) },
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
    answeredQuestions = answeredQuestions.map { it.toDto() },
    passedTrainings = passedTrainings.map { MigrationPassedTrainingDto(it.passedAtMillis, it.mode, it.lesson, it.choices) },
    earnedBadges = earnedBadges.map { MigrationEarnedBadgeDto(it.achievement, it.level, it.earnedAtMillis) },
    customPractices = customPractices.map { it.toDto() },
    melodyProjects = melodyProjects.map { it.toDto() },
)

fun MigrationSnapshotDto.toDomain() = MigrationSnapshot(
    audioMedias = audioMedias.map { it.toDomain() },
    playlists = playlists.map { it.toDomain() },
    tracks = tracks.map { MigrationTrack(it.playlistId, it.audioMediaId, it.sequence, it.createdTimeMillis) },
    editProjects = editProjects.map { MigrationEditProject(it.audioMediaId, it.timelineJson) },
    steps = steps.map { MigrationStep(it.createdTimeMillis, it.stepSensor) },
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
    answeredQuestions = answeredQuestions.map { it.toDomain() },
    passedTrainings = passedTrainings.map { MigrationPassedTraining(it.passedAtMillis, it.mode, it.lesson, it.choices) },
    earnedBadges = earnedBadges.map { MigrationEarnedBadge(it.achievement, it.level, it.earnedAtMillis) },
    customPractices = customPractices.map { it.toDomain() },
    melodyProjects = melodyProjects.mapNotNull { it.toDomainOrNull() },
)

/** 모르는 값은 버리지 않고 가장 흔한 것으로 읽는다. 기록 자체(횟수·시간)가 더 중하다. */
internal fun String.toListenStartReason(): ListenStartReason =
    runCatching { ListenStartReason.valueOf(this) }.getOrDefault(ListenStartReason.USER_SELECTED)

private fun MigrationAnsweredQuestion.toDto() = MigrationAnsweredQuestionDto(
    answeredAtMillis = answeredAtMillis,
    sessionStartedAtMillis = sessionStartedAtMillis,
    mode = mode,
    lesson = lesson,
    choices = choices,
    answer = answer,
    chosen = chosen,
    elapsedMillis = elapsedMillis,
    soundKind = soundKind,
)

private fun MigrationAnsweredQuestionDto.toDomain() = MigrationAnsweredQuestion(
    answeredAtMillis = answeredAtMillis,
    sessionStartedAtMillis = sessionStartedAtMillis,
    mode = mode,
    lesson = lesson,
    choices = choices,
    answer = answer,
    chosen = chosen,
    elapsedMillis = elapsedMillis,
    soundKind = soundKind,
)

private fun MigrationCustomPractice.toDto() = MigrationCustomPracticeDto(
    createdAtMillis = createdAtMillis,
    name = name,
    soundKind = soundKind,
    choices = choices,
    level = level,
    listenLimit = listenLimit,
    questionCount = questionCount,
)

private fun MigrationCustomPracticeDto.toDomain() = MigrationCustomPractice(
    createdAtMillis = createdAtMillis,
    name = name,
    soundKind = soundKind,
    choices = choices,
    level = level,
    listenLimit = listenLimit,
    questionCount = questionCount,
)

private fun MigrationMelodyProject.toDto() = MigrationMelodyProjectDto(
    name = name,
    scoreJson = MelodyScoreJson.encode(score),
    createdTimeMillis = createdTimeMillis,
    changedTimeMillis = changedTimeMillis,
    savedTimeMillis = savedTimeMillis,
    audioMediaId = audioMediaId,
)

private fun MigrationMelodyProjectDto.toDomainOrNull(): MigrationMelodyProject? {
    return MigrationMelodyProject(
        name = name,
        score = MelodyScoreJson.decode(scoreJson) ?: return null,
        createdTimeMillis = createdTimeMillis,
        changedTimeMillis = changedTimeMillis,
        savedTimeMillis = savedTimeMillis,
        audioMediaId = audioMediaId,
    )
}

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

// 기기 원본은 형식에 따로 적지 않고 음원 이름에 담는다. 옛 백업도 같은 이름이다.
private fun MigrationAudioMedia.toDto() = MigrationAudioMediaDto(
    id = id,
    source = source,
    name = name,
    artist = artist,
    description = description,
    rawAudioDurationSeconds = rawAudioDurationSeconds,
    audioFileName = when (val file = audioFile) {
        is MigrationAudioFile.App -> file.name
        is MigrationAudioFile.Device -> DeviceAudioTransferName.build(file.sha256, file.uri)
    },
    imageFileName = imageFileName,
    lyricFileName = lyricFileName,
    tjKaraokeNumber = tjKaraokeNumber,
    editedAudioFileName = editedAudioFileName,
    editedAudioDurationSeconds = editedAudioDurationSeconds,
    createdTimeMillis = createdTimeMillis,
    lyricsEditedTimeMillis = lyricsEditedTimeMillis,
    audioEditedTimeMillis = audioEditedTimeMillis,
    thumbnailEditedTimeMillis = thumbnailEditedTimeMillis,
)

private fun MigrationAudioMediaDto.toDomain() = MigrationAudioMedia(
    id = id,
    source = source,
    name = name,
    artist = artist,
    description = description,
    rawAudioDurationSeconds = rawAudioDurationSeconds,
    audioFile = DeviceAudioTransferName.deviceAudioOf(audioFileName) ?: MigrationAudioFile.App(audioFileName),
    imageFileName = imageFileName,
    lyricFileName = lyricFileName,
    tjKaraokeNumber = tjKaraokeNumber,
    editedAudioFileName = editedAudioFileName,
    editedAudioDurationSeconds = editedAudioDurationSeconds,
    createdTimeMillis = createdTimeMillis,
    lyricsEditedTimeMillis = lyricsEditedTimeMillis,
    audioEditedTimeMillis = audioEditedTimeMillis,
    thumbnailEditedTimeMillis = thumbnailEditedTimeMillis,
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
