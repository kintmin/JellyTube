package com.kintmin.data.local_db.mapper

import com.kintmin.data.file_share.toListenStartReason
import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AudioEditProjectEntity
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.CustomPracticeEntity
import com.kintmin.data.local_db.model.EarnedBadgeEntity
import com.kintmin.data.local_db.model.KaraokePitchEntity
import com.kintmin.data.local_db.model.ListenEventEntity
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.PassedTrainingEntity
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_db.model.PlaylistTrackEntity
import com.kintmin.data.local_db.model.StepEntity
import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationEarnedBadge
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationKaraokePitch
import com.kintmin.domain.device_transfer.model.MigrationListenEvent
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPassedTraining
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.playlist.model.PlaylistType

internal fun AudioMediaEntity.toMigration() = MigrationAudioMedia(
    id = id,
    source = source,
    name = name,
    artist = artist,
    description = description,
    rawAudioDurationSeconds = rawAudioDurationSeconds,
    audioFile = audioFileNameWithExt?.let(MigrationAudioFile::App)
        ?: MigrationAudioFile.Device(
            uri = checkNotNull(deviceAudioUri) { "원본이 없는 곡: id=$id" },
            sha256 = checkNotNull(deviceAudioSha256) { "원본 해시가 없는 곡: id=$id" },
        ),
    // 이전은 보이던 썸네일 하나만 옮긴다. 받는 기기에서는 그것이 정본이 되고, 원본은 꾸민 문서의 바탕으로만 남는다.
    imageFileName = customImageFileNameWithExt ?: imageFileNameWithExt,
    lyricFileName = lyricFileNameWithExt,
    tjKaraokeNumber = tjKaraokeNumber,
    editedAudioFileName = editedAudioFileNameWithExt,
    editedAudioDurationSeconds = editedAudioDurationSeconds,
    createdTimeMillis = rawCreatedTime,
    lyricsEditedTimeMillis = lyricsEditedTime,
    audioEditedTimeMillis = audioEditedTime,
    thumbnailEditedTimeMillis = thumbnailEditedTime,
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

internal fun AnsweredQuestionEntity.toMigration() = MigrationAnsweredQuestion(
    answeredAtMillis = answeredAt,
    sessionStartedAtMillis = sessionStartedAt,
    mode = mode,
    lesson = lesson,
    choices = choices,
    answer = answer,
    chosen = chosen,
    elapsedMillis = elapsedMs,
    soundKind = soundKind,
)

internal fun PassedTrainingEntity.toMigration() = MigrationPassedTraining(passedAt, mode, lesson, choices)

internal fun EarnedBadgeEntity.toMigration() = MigrationEarnedBadge(achievement, level, earnedAt)

internal fun CustomPracticeEntity.toMigration() = MigrationCustomPractice(
    createdAtMillis = createdAt,
    name = name,
    soundKind = soundKind,
    choices = choices,
    level = level,
    listenLimit = listenLimit,
    questionCount = questionCount,
)

/** 읽을 수 없는 악보면 null. 가리키는 음원을 알 수 없어 옮길 수 없다. */
internal fun MelodyProjectEntity.toMigrationOrNull(): MigrationMelodyProject? {
    return MigrationMelodyProject(
        name = name,
        score = MelodyScoreJson.decode(scoreJson) ?: return null,
        createdTimeMillis = createdTime,
        changedTimeMillis = changedTime,
        savedTimeMillis = savedTime,
        audioMediaId = audioMediaId,
        id = id,
    )
}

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
