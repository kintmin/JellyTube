package com.kintmin.domain.thumbnail_edit.model

/**
 * 아래 그림과 섞는 방식.
 *
 * [Difference] 가 "빼기" 자리를 메운다 — 그리는 엔진에 뺄셈 블렌드가 없다.
 */
enum class ThumbnailLayerBlend {
    Normal,
    Overlay,
    Add,
    Difference,
}
