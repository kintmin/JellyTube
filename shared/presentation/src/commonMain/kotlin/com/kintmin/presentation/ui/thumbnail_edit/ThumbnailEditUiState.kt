package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.graphics.ImageBitmap
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailLayerTarget
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool

data class ThumbnailEditUiState(
    val isLoading: Boolean,
    val isSaving: Boolean,
    /** 고른 도구. 고르지 않았으면 보기만 한다. */
    val tool: ThumbnailTool?,
    val penStyle: ThumbnailPenStyle,
    val eraserStyle: ThumbnailEraserStyle,
    /** 지우개가 지울 자리. 레이어 패널이 생기기 전에는 지우개 설정에서 고른다. */
    val layerTarget: ThumbnailLayerTarget,
    val canUndo: Boolean,
    val canRedo: Boolean,
    /** 불러온 뒤로 문서가 바뀌었는지. 되돌리기로 원래대로 온 것은 바뀐 것이 아니다. */
    val isDirty: Boolean,
    val document: ThumbnailEditDocument,
    /** 레이어가 가리키는 그림을 미리 읽어 둔 것. 제스처마다 다시 읽지 않는다. */
    val images: Map<String, ImageBitmap>,
) {

    companion object {

        fun initial() = ThumbnailEditUiState(
            isLoading = true,
            isSaving = false,
            tool = null,
            penStyle = ThumbnailPenStyle(),
            eraserStyle = ThumbnailEraserStyle(),
            layerTarget = ThumbnailLayerTarget.Pen,
            canUndo = false,
            canRedo = false,
            isDirty = false,
            document = ThumbnailEditDocument.empty(),
            images = emptyMap(),
        )

        fun getMock() = initial().copy(isLoading = false)
    }
}
