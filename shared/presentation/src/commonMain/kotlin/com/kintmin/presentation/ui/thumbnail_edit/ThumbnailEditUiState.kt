package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.graphics.ImageBitmap
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument

data class ThumbnailEditUiState(
    val isLoading: Boolean,
    val isSaving: Boolean,
    val isCropMode: Boolean,
    val document: ThumbnailEditDocument,
    /** 레이어가 가리키는 그림을 미리 읽어 둔 것. 제스처마다 다시 읽지 않는다. */
    val images: Map<String, ImageBitmap>,
) {

    companion object {

        fun initial() = ThumbnailEditUiState(
            isLoading = true,
            isSaving = false,
            isCropMode = false,
            document = ThumbnailEditDocument.empty(),
            images = emptyMap(),
        )

        fun getMock() = initial().copy(isLoading = false)
    }
}
