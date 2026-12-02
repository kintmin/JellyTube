package com.kintmin.domain.thumbnail_edit.repository

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget

interface ThumbnailEditRepository {

    /** 편집 화면을 열 때 필요한 것을 한 번에 읽는다. */
    suspend fun fetchEditSession(target: ThumbnailEditTarget, targetId: Int): Result<ThumbnailEditSession>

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
