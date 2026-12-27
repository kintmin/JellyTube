package com.kintmin.domain.device_transfer.model

data class MigrationPlan(
    val newAudioMedias: List<MigrationAudioMedia>,
    /** 보내는 쪽 순서대로. 받는 쪽 목록 맨 뒤에 붙인다. */
    val newPlaylists: List<MigrationPlaylist>,
    val trackAdditions: List<MigrationTrackAddition>,
    /** 이전으로 USER 플레이리스트에 들어가게 된 기존 곡. 미분류에서 뺀다. */
    val uncategorizedRemovals: List<Int>,
    val editProjects: List<MigrationEditProject>,
    /** 새로 들어오는 곡·플레이리스트의 것만 담는다. 합쳐지는 자리의 것을 덮으면 받는 쪽이 꾸민 것이 사라진다. */
    val audioMediaThumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
    val playlistThumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
    /** 새로 들어오는 곡의 것만 담는다. 합쳐지는 곡은 받는 쪽 분석을 그대로 둔다. */
    val karaokePitches: List<MigrationKaraokePitch> = emptyList(),
    val steps: List<MigrationStep>,
    val requiredFiles: Set<MigrationFile>,
    /** 보내는 쪽 플레이리스트 id 가 받는 쪽 어디로 가는지. 다운로드 대상 설정을 옮길 때 쓴다. */
    val playlistRefBySourceId: Map<Int, MigrationRef>,
    val listenEvents: List<MigrationListenEventAddition> = emptyList(),
    val answeredQuestions: List<MigrationAnsweredQuestion> = emptyList(),
    val passedTrainings: List<MigrationPassedTraining> = emptyList(),
    val earnedBadges: List<MigrationEarnedBadge> = emptyList(),
    val customPractices: List<MigrationCustomPractice> = emptyList(),
    val melodyProjects: List<MigrationMelodyProjectAddition> = emptyList(),
    val melodyProjectFills: List<MigrationMelodyProjectFill> = emptyList(),
    /**
     * 곡·플레이리스트를 만든 시각과 곡을 담은 시각을 보내는 쪽 것 그대로 둘지. 내 데이터를 옮기거나 되돌릴 때만
     * 참이다 — 남이 골라 보낸 것은 받은 순간이 그 시각이다. 가사·음원을 고친 시각은 받는 사람이 고친 것이 아니므로 비운다.
     */
    val keepsOriginalTime: Boolean = true,
)
