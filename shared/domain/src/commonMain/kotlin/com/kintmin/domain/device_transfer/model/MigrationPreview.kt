package com.kintmin.domain.device_transfer.model

/** 받는 기기가 파일을 받기 전에 보는 요약. 이것을 보고 [MigrationChoice] 를 정한다. */
data class MigrationPreview(
    val newAudioMediaCount: Int,
    val playlists: List<MigrationPreviewPlaylist>,
    /** 플레이리스트 없이 곡만 왔다. 담을 자리를 받는 사람이 정해야 한다. */
    val needsAudioMediaDestination: Boolean,
    /** 받을 파일 크기의 합. 비밀을 받을지에 따라 다르다. 원본에서 다시 받는 곡은 보내는 쪽 크기로 어림한다. */
    val receiveBytesWithSecret: Long = 0,
    val receiveBytesWithoutSecret: Long = 0,
    /** 읽지 못하면 null 이다. */
    val availableStorageBytes: Long? = null,
    val melodyProjectsWithSecret: MigrationPreviewMelodyProjects = MigrationPreviewMelodyProjects(),
    val melodyProjectsWithoutSecret: MigrationPreviewMelodyProjects = MigrationPreviewMelodyProjects(),
    /** 프로젝트가 함께 왔으면 거짓이다. 얹은 곡이 비밀 곡이 되면 그 프로젝트의 레이어가 끊긴다. */
    val allowsSecretDestination: Boolean = true,
) {
    val conflictingPlaylists: List<MigrationPreviewPlaylist> get() = playlists.filter { it.isConflicting }
    val secretPlaylistCount: Int get() = playlists.count { it.isSecret }
}

data class MigrationPreviewMelodyProjects(
    val newCount: Int = 0,
    /** 받는 기기에 이미 있어 새로 들이지 않는 것. 비밀 곡의 것은 있다는 사실이 드러나므로 세지 않는다. */
    val existingCount: Int = 0,
)

data class MigrationPreviewPlaylist(
    /** 보내는 기기의 id. [MigrationChoice.mergingPlaylistSourceIds] 가 이것을 가리킨다. */
    val sourceId: Int,
    val name: String,
    val audioMediaCount: Int,
    val isSecret: Boolean,
    /** 받는 기기에 같은 이름·종류가 이미 있다. */
    val isConflicting: Boolean,
)
