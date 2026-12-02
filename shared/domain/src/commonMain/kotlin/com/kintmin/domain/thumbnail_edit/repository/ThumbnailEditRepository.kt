package com.kintmin.domain.thumbnail_edit.repository

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget

interface ThumbnailEditRepository {

    /** 꾸민 적이 없거나 문서를 읽을 수 없으면 null. */
    suspend fun fetchDocument(target: ThumbnailEditTarget, targetId: Int): Result<ThumbnailEditDocument?>

    suspend fun saveDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
    ): Result<Unit>

    suspend fun clearDocument(target: ThumbnailEditTarget, targetId: Int): Result<Unit>

    /**
     * 꾸민 결과를 대상의 썸네일로 붙이고 문서를 함께 저장한다.
     *
     * 확장자는 그림을 만든 쪽이 정한다 — 플랫폼마다 쓸 수 있는 인코더가 다르다.
     */
    suspend fun applyDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
        imageData: ByteArray,
        imageExt: String,
    ): Result<Unit>
}
