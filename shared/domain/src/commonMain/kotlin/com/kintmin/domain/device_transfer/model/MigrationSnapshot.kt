package com.kintmin.domain.device_transfer.model

/** 한 기기의 DB 를 이전 비교에 필요한 만큼 옮긴 것. */
data class MigrationSnapshot(
    val audioMedias: List<MigrationAudioMedia>,
    val playlists: List<MigrationPlaylist>,
    val tracks: List<MigrationTrack>,
    val editProjects: List<MigrationEditProject>,
    val steps: List<MigrationStep>,
    /** 꾸민 썸네일을 옮겨 간 기기에서도 이어 고칠 수 있게 함께 싣는다. */
    val audioMediaThumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
    val playlistThumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
    val karaokePitches: List<MigrationKaraokePitch> = emptyList(),
    val listenEvents: List<MigrationListenEvent> = emptyList(),
    val answeredQuestions: List<MigrationAnsweredQuestion> = emptyList(),
    val passedTrainings: List<MigrationPassedTraining> = emptyList(),
    val earnedBadges: List<MigrationEarnedBadge> = emptyList(),
    val customPractices: List<MigrationCustomPractice> = emptyList(),
    val melodyProjects: List<MigrationMelodyProject> = emptyList(),
)
