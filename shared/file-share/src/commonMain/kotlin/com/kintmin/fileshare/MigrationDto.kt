package com.kintmin.fileshare

import kotlinx.serialization.Serializable

@Serializable
data class MigrationPairRequest(
    val code: String,
    /** 보내는 기기 화면에 연결된 상대로 보여 준다. */
    val deviceName: String,
)

@Serializable
data class MigrationPairResponse(
    val token: String,
)

@Serializable
data class MigrationFinishRequest(
    val newAudioMediaCount: Int,
    val failedCount: Int,
    val newMelodyProjectCount: Int = 0,
)

@Serializable
data class MigrationManifestDto(
    val formatVersion: Int,
    val snapshot: MigrationSnapshotDto,
    val files: List<MigrationFileDto>,
    val downloadSettings: MigrationDownloadSettingsDto? = null,
    /** 기기를 통째로 옮기는 전송인지. 받는 쪽이 만든 시각을 그대로 둘지 이것으로 정한다. */
    val isDeviceMove: Boolean = false,
)

@Serializable
data class MigrationDownloadSettingsDto(
    val shouldInsertAtTop: Boolean,
    val playlistId: Int? = null,
)

@Serializable
data class MigrationSnapshotDto(
    val audioMedias: List<MigrationAudioMediaDto>,
    val playlists: List<MigrationPlaylistDto>,
    val tracks: List<MigrationTrackDto>,
    val editProjects: List<MigrationEditProjectDto>,
    val steps: List<MigrationStepDto>,
    /** 옛 보내는 쪽에는 없던 자리다. 기본값이 있어야 옛 기기와 옛 백업을 읽을 수 있다. */
    val audioMediaThumbnailEdits: List<MigrationThumbnailEditDto> = emptyList(),
    val playlistThumbnailEdits: List<MigrationThumbnailEditDto> = emptyList(),
    val karaokePitches: List<MigrationKaraokePitchDto> = emptyList(),
    val listenEvents: List<MigrationListenEventDto> = emptyList(),
    val answeredQuestions: List<MigrationAnsweredQuestionDto> = emptyList(),
    val passedTrainings: List<MigrationPassedTrainingDto> = emptyList(),
    val earnedBadges: List<MigrationEarnedBadgeDto> = emptyList(),
    val customPractices: List<MigrationCustomPracticeDto> = emptyList(),
    val melodyProjects: List<MigrationMelodyProjectDto> = emptyList(),
)

/** [scoreJson] 은 앱이 저장하는 악보 그대로다. 모르는 형식이면 받는 쪽이 그 프로젝트를 버린다. */
@Serializable
data class MigrationMelodyProjectDto(
    val name: String,
    val scoreJson: String,
    val createdTimeMillis: Long,
    val changedTimeMillis: Long,
    val savedTimeMillis: Long? = null,
    val audioMediaId: Int? = null,
)

/** [targetId] 는 곡 id 이거나 플레이리스트 id 다 — 어느 쪽인지는 담긴 목록이 가른다. */
@Serializable
data class MigrationThumbnailEditDto(
    val targetId: Int,
    val documentJson: String,
    /** 문서가 가리키는 그림 파일들. 받는 쪽이 이 파일도 받아야 문서를 다시 그릴 수 있다. */
    val imageFileNames: List<String> = emptyList(),
)

@Serializable
data class MigrationAudioMediaDto(
    val id: Int,
    val source: String,
    val name: String,
    val artist: String,
    val description: String,
    val rawAudioDurationSeconds: Long? = null,
    val audioFileName: String,
    val imageFileName: String? = null,
    val lyricFileName: String? = null,
    val tjKaraokeNumber: String? = null,
    val editedAudioFileName: String? = null,
    val editedAudioDurationSeconds: Long? = null,
    val createdTimeMillis: Long,
    val lyricsEditedTimeMillis: Long? = null,
    val audioEditedTimeMillis: Long? = null,
    val thumbnailEditedTimeMillis: Long? = null,
)

@Serializable
data class MigrationPlaylistDto(
    val id: Int,
    val name: String,
    val description: String,
    val customImageFileName: String? = null,
    val sequence: Int,
    /** `PlaylistType` 의 name. */
    val type: String,
    val createdTimeMillis: Long,
)

@Serializable
data class MigrationTrackDto(
    val playlistId: Int,
    val audioMediaId: Int,
    val sequence: Int,
    val createdTimeMillis: Long? = null,
)

/** 곡이나 플레이리스트가 지워진 기록은 그 id 가 null 이다. */
@Serializable
data class MigrationListenEventDto(
    val startedAtMillis: Long,
    val audioMediaId: Int? = null,
    val playlistId: Int? = null,
    val listenedMillis: Long,
    val startReason: String,
    val isSecret: Boolean = false,
)

/** 뮤직랩에서 답한 문제 하나. 이름들은 받는 앱이 모르는 것이어도 그대로 저장한다. */
@Serializable
data class MigrationAnsweredQuestionDto(
    val answeredAtMillis: Long,
    val sessionStartedAtMillis: Long,
    val mode: String,
    val lesson: String? = null,
    val choices: String,
    val answer: String,
    val chosen: String,
    val elapsedMillis: Long,
    val soundKind: String? = null,
)

/** 기준을 넘긴 트레이닝 한 판. 이름들은 받는 앱이 모르는 것이어도 그대로 저장한다. */
@Serializable
data class MigrationPassedTrainingDto(
    val passedAtMillis: Long,
    val mode: String,
    val lesson: String,
    val choices: String,
)

/** 뮤직랩에서 직접 만든 연습. 이름들은 받는 앱이 모르는 것이어도 그대로 저장한다. */
@Serializable
data class MigrationCustomPracticeDto(
    val createdAtMillis: Long,
    val name: String,
    val soundKind: String,
    val choices: String,
    val level: String? = null,
    val listenLimit: Int? = null,
    val questionCount: Int,
)

/** 뮤직랩에서 받은 뱃지. [achievement] 는 받는 앱이 모르는 것이어도 그대로 저장한다. */
@Serializable
data class MigrationEarnedBadgeDto(
    val achievement: String,
    val level: Int,
    val earnedAtMillis: Long,
)

/** [notesJson] 은 받는 앱이 그대로 저장한다. 읽지 못하는 형식이면 받는 앱이 다시 분석하게 한다. */
@Serializable
data class MigrationKaraokePitchDto(
    val audioMediaId: Int,
    val notesJson: String,
)

@Serializable
data class MigrationEditProjectDto(
    val audioMediaId: Int,
    val timelineJson: String,
)

@Serializable
data class MigrationStepDto(
    val createdTimeMillis: Long,
    val stepSensor: Long,
)

@Serializable
data class MigrationFileDto(
    /** `MigrationFileKind` 의 name. 경로에도 이 값을 쓴다. */
    val kind: String,
    val name: String,
    val size: Long,
)
