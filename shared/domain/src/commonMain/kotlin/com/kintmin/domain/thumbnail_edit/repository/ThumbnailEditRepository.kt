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
}
