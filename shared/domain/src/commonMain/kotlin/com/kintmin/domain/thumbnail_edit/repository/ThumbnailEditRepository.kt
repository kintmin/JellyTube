package com.kintmin.domain.thumbnail_edit.repository

import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget

interface ThumbnailEditRepository {

    /** 편집 화면을 열 때 필요한 것을 한 번에 읽는다. */
    suspend fun fetchEditSession(target: ThumbnailEditTarget, targetId: Int): Result<ThumbnailEditSession>

    /**
     * 편집에 쓸 그림을 들여와 보관한다. 아직 어느 문서에도 붙지 않은 파일이라, 쓰이지 않으면
     * 쓰지 않는 파일 치우기가 거둬 간다.
     */
    suspend fun importImage(imageData: ByteArray, ext: String): Result<ImportedThumbnailImage>

    /** 꾸민 문서들이 가리키는 그림 파일의 전체 경로. 쓰지 않는 파일 치우기가 이것을 지우면 안 된다. */
    suspend fun listReferencedImageFileFullPaths(): Result<List<String>>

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
