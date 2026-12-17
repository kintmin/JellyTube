package com.kintmin.domain.audio_media.model

/** 한 시점에 읽은 일반 곡과 비밀 곡. 따로 읽으면 옮겨 가는 곡이 양쪽에 겹치거나 빠진다. */
data class AudioMediaListBySecret(
    val general: List<AudioMedia>,
    val secret: List<AudioMedia>,
)
