package com.kintmin.domain.thumbnail_edit.repository

import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import kotlinx.coroutines.flow.Flow

interface ThumbnailEditRepository {

    suspend fun fetchEditSession(target: ThumbnailEditTarget, targetId: Int): Result<ThumbnailEditSession>

    suspend fun importImage(imageData: ByteArray, ext: String): Result<ImportedThumbnailImage>

    fun observeHasEditDocument(target: ThumbnailEditTarget, targetId: Int): Flow<Boolean>

    suspend fun listReferencedImageFileFullPaths(): Result<List<String>>

    suspend fun applyDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
        imageData: ByteArray,
        imageExt: String,
    ): Result<Unit>

    suspend fun saveDocument(target: ThumbnailEditTarget, targetId: Int, document: ThumbnailEditDocument): Result<Unit>

    suspend fun saveToGallery(imageData: ByteArray, ext: String): Result<Unit>
}
