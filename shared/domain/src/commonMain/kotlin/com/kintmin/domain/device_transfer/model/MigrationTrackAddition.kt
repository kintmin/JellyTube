package com.kintmin.domain.device_transfer.model

/** 한 플레이리스트 맨 뒤에 이 순서대로 붙일 곡들. */
data class MigrationTrackAddition(
    val playlist: MigrationRef,
    val audioMedias: List<MigrationRef>,
    /** 보내는 쪽에서 그 곡을 담은 시각. 없는 곡은 받는 순간으로 적는다. */
    val createdTimeMillisByAudioMedia: Map<MigrationRef, Long> = emptyMap(),
)
