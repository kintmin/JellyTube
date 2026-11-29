package com.kintmin.domain.data_migration.model

/** 받는 기기가 파일을 받기 전에 보는 요약. 이것을 보고 [MigrationChoice] 를 정한다. */
data class MigrationPreview(
    val newAudioMediaCount: Int,
    val playlists: List<MigrationPreviewPlaylist>,
    /** 플레이리스트 없이 곡만 왔다. 담을 자리를 받는 사람이 정해야 한다. */
    val needsAudioMediaDestination: Boolean,
    /** 받을 파일 크기의 합. 비밀을 받을지에 따라 다르다. 원본에서 다시 받는 곡은 보내는 쪽 크기로 어림한다. */
    val receiveBytesWithSecret: Long = 0,
    val receiveBytesWithoutSecret: Long = 0,
    /** 이 기기에 남은 공간. 읽지 못하면 null 이다. */
    val availableStorageBytes: Long? = null,
) {
    fun receiveBytes(includesSecret: Boolean): Long =
        if (includesSecret) receiveBytesWithSecret else receiveBytesWithoutSecret

    val conflictingPlaylists: List<MigrationPreviewPlaylist> get() = playlists.filter { it.isConflicting }
    val secretPlaylistCount: Int get() = playlists.count { it.isSecret }
}

data class MigrationPreviewPlaylist(
    /** 보내는 기기의 id. [MigrationChoice.mergingPlaylistSourceIds] 가 이것을 가리킨다. */
    val sourceId: Int,
    val name: String,
    val audioMediaCount: Int,
    val isSecret: Boolean,
    /** 받는 기기에 같은 이름·종류가 이미 있다. */
    val isConflicting: Boolean,
)
