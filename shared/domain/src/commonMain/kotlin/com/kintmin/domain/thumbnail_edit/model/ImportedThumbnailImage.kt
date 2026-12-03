package com.kintmin.domain.thumbnail_edit.model

/**
 * 편집에 쓰려고 들여온 그림.
 *
 * 문서는 [fileNameWithExt] 만 담고, [fileFullPath] 는 지금 화면이 읽기 위한 것이다 — 경로는
 * 기기마다 달라 문서에 담으면 옮겨 간 기기에서 어긋난다.
 */
class ImportedThumbnailImage(
    val fileNameWithExt: String,
    val fileFullPath: String,
)
