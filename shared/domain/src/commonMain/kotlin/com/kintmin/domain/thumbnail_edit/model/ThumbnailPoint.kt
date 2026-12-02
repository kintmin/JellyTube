package com.kintmin.domain.thumbnail_edit.model

/** 캔버스 안의 자리. 도트 단위로 편집하므로 정수이고, 그래서 문서 용량도 절반이다. */
data class ThumbnailPoint(
    val x: Int,
    val y: Int,
)
