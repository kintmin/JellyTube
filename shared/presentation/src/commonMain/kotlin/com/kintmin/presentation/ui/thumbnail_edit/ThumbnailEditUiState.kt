package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.graphics.ImageBitmap
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool

data class ThumbnailEditUiState(
    val isLoading: Boolean,
    val isSaving: Boolean,
    /** 고른 도구. 고르지 않았으면 보기만 한다. */
    val tool: ThumbnailTool?,
    /** 고른 도구의 설정 패널이 펼쳐져 있는지. 캔버스를 만지면 접혀 툴바만 남는다. */
    val isToolPanelExpanded: Boolean,
    val penStyle: ThumbnailPenStyle,
    val eraserStyle: ThumbnailEraserStyle,
    /** 아래에서 위로 쌓인 그림 중 지금 다루는 것. */
    val selectedLayerIndex: Int?,
    val canUndo: Boolean,
    val canRedo: Boolean,
    /** 불러온 뒤로 문서가 바뀌었는지. 되돌리기로 원래대로 온 것은 바뀐 것이 아니다. */
    val isDirty: Boolean,
    val document: ThumbnailEditDocument,
    /** 레이어가 가리키는 그림을 미리 읽어 둔 것. 제스처마다 다시 읽지 않는다. */
    val images: Map<String, ImageBitmap>,
) {

    /**
     * 다른 도구는 패널을 펼친 채로 고르고, 고른 도구는 접혔으면 펼치고 펼쳤으면 푼다. 푸는 길이
     * 있어야 한 손가락으로 캔버스를 미는 보기 상태로 돌아갈 수 있다.
     */
    fun clickTool(clicked: ThumbnailTool): ThumbnailEditUiState = when {
        tool != clicked -> copy(tool = clicked, isToolPanelExpanded = true)
        clicked.hasSettingsPanel && !isToolPanelExpanded -> copy(isToolPanelExpanded = true)
        else -> copy(tool = null)
    }

    companion object {

        fun initial() = ThumbnailEditUiState(
            isLoading = true,
            isSaving = false,
            tool = null,
            isToolPanelExpanded = true,
            penStyle = ThumbnailPenStyle(),
            eraserStyle = ThumbnailEraserStyle(),
            selectedLayerIndex = null,
            canUndo = false,
            canRedo = false,
            isDirty = false,
            document = ThumbnailEditDocument.empty(),
            images = emptyMap(),
        )

        fun getMock() = initial().copy(isLoading = false)
    }
}
