package com.kintmin.domain.thumbnail_edit.repository

import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import kotlinx.coroutines.flow.Flow

interface ThumbnailEditRepository {

    /** 편집 화면을 열 때 필요한 것을 한 번에 읽는다. */
    suspend fun fetchEditSession(target: ThumbnailEditTarget, targetId: Int): Result<ThumbnailEditSession>

    /**
     * 편집에 쓸 그림을 들여와 보관한다. 저장하기 전에는 어느 문서에도 붙지 않지만 이 실행이 끝날
     * 때까지는 [listReferencedImageFileFullPaths] 에 든다. 저장하지 않은 것은 다음 실행의
     * 쓰지 않는 파일 치우기가 거둬 간다.
     */
    suspend fun importImage(imageData: ByteArray, ext: String): Result<ImportedThumbnailImage>

    /** 꾸민 기록이 있는지. 썸네일을 바꾸면 그 기록이 사라지므로 바꾸기 전에 묻는 데 쓴다. */
    fun observeHasEditDocument(target: ThumbnailEditTarget, targetId: Int): Flow<Boolean>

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
