package com.kintmin.domain.audio_media.model

/** 저장된 파일의 헤더에서 읽은 값이다. 앱이 들일 때 줄이고 다시 인코딩하므로 받아 온 원본과 다를 수 있다. */
data class ImageFileInfo(
    /** 화면에 그려지는 방향 기준이다 — 회전 정보가 있으면 반영한 값이다. */
    val widthPx: Int,
    val heightPx: Int,
    val format: ImageFileFormat,
)
