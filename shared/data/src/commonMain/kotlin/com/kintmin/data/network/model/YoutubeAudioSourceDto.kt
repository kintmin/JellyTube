package com.kintmin.data.network.model

/** 음원은 늘 MP4 의 AAC(m4a)다. */
data class YoutubeAudioSourceDto(
    val url: String,
    /** 서명된 단기 주소라 추출 때와 다른 헤더로 받으면 거부될 수 있다. */
    val httpHeaders: Map<String, String>,
    val formatId: String,
    /** 정확한 값이 없으면 null 이다. 어림값은 크기 검증을 망가뜨린다. */
    val fileSize: Long?,
    val title: String?,
    val thumbnailUrl: String?,
    val durationSeconds: Long?,
    val uploader: String?,
    val description: String?,
    /** 어느 클라이언트가 통했는지. 막히기 시작하는 것을 로그로 먼저 알기 위해 둔다. */
    val clientName: String,
)
