package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.graphics.ImageBitmap
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.ui.thumbnail_edit.palette.withRecentColor
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailColorTarget
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool

data class ThumbnailEditUiState(
    val isLoading: Boolean,
    val isSaving: Boolean,
    val isSavingToDevice: Boolean,
    val isPlaylist: Boolean,
    /** 고른 사진이나 저장해 둔 편집이 있는지. */
    val hasSavedChange: Boolean,
    val canRestoreOriginal: Boolean,
    /** 고른 도구. 고르지 않았으면 보기만 한다. */
    val tool: ThumbnailTool?,
    /** 고른 도구의 설정 패널이 펼쳐져 있는지. 캔버스를 만지면 접혀 툴바만 남는다. */
    val isToolPanelExpanded: Boolean,
    /** 이 화면에서 펜이 닿은 적이 있는지. 그 뒤로 펜 전용 스위치가 보인다. */
    val isStylusDetected: Boolean,
    val isStylusOnly: Boolean,
    val penStyle: ThumbnailPenStyle,
    val eraserStyle: ThumbnailEraserStyle,
    /** 아래에서 위로 쌓인 그림 중 지금 다루는 것. */
    val selectedLayerIndex: Int?,
    val isBackgroundSelected: Boolean,
    /** 펜 설정 패널이 팔레트 뷰인지. 접었다 펴도 보던 뷰로 돌아온다. */
    val isPenPaletteOpen: Boolean,
    val colorPickTarget: ThumbnailColorTarget?,
    /** 이 화면에서 쓴 색, 최근 것이 앞이다. 화면을 나가면 사라진다. */
    val recentColors: List<Int>,
    val canUndo: Boolean,
    val canRedo: Boolean,
    /** 불러온 뒤로 문서가 바뀌었는지. 되돌리기로 원래대로 온 것은 바뀐 것이 아니다. */
    val isDirty: Boolean,
    val document: ThumbnailEditDocument,
    /** 레이어가 가리키는 그림을 미리 읽어 둔 것. 제스처마다 다시 읽지 않는다. */
    val images: Map<String, ImageBitmap>,
) {

    /** 이때 화면이 닫히면 하던 저장이 끊긴다. */
    val isBusy: Boolean get() = isSaving || isSavingToDevice

    val canSave: Boolean get() = !isLoading && !isBusy

    val canSaveDraft: Boolean get() = isDirty && canSave

    val canRevert: Boolean get() = (hasSavedChange || isDirty) && canRestoreOriginal && canSave

    /** 펜 전용일 때 펜과 지우개는 펜으로만 긋고, 손가락은 캔버스를 민다. */
    val isFingerPanOnly: Boolean
        get() = isStylusOnly && (tool == ThumbnailTool.Pen || tool == ThumbnailTool.Erase)

    val isPaletteShown: Boolean
        get() = isToolPanelExpanded &&
            ((tool == ThumbnailTool.Pen && isPenPaletteOpen) || (tool == ThumbnailTool.Layer && isBackgroundSelected))

    /** 다른 도구는 패널을 펼친 채로 고르고, 고른 도구는 패널만 여닫는다. 푸는 길은 [clickMove] 다. */
    fun clickTool(clicked: ThumbnailTool): ThumbnailEditUiState {
        val next = when {
            tool != clicked -> copy(tool = clicked, isToolPanelExpanded = true)
            clicked.hasSettingsPanel -> copy(isToolPanelExpanded = !isToolPanelExpanded)
            else -> this
        }
        return next.copy(colorPickTarget = null)
    }

    /** 도구를 풀어 한 손가락으로 캔버스를 미는 보기 상태로 돌아간다. */
    fun clickMove(): ThumbnailEditUiState = copy(tool = null, colorPickTarget = null)

    /**
     * 캔버스에 손가락이 닿으면 패널을 접는다. **스포이드 중에는 접지 않는다** — 집은 색은 패널에
     * 나타나므로 접으면 확정한 뒤에 그 색을 볼 수 없다.
     */
    fun touchCanvas(): ThumbnailEditUiState =
        if (colorPickTarget != null) this else copy(isToolPanelExpanded = false)

    /** 펜이 처음 닿으면 펜 전용을 켠다. 그 뒤의 펜 입력은 사용자가 정한 것을 바꾸지 않는다. */
    fun detectStylus(): ThumbnailEditUiState =
        if (isStylusDetected) this else copy(isStylusDetected = true, isStylusOnly = true)

    fun toggleStylusOnly(): ThumbnailEditUiState = copy(isStylusOnly = !isStylusOnly)

    fun toggleEyedropper(target: ThumbnailColorTarget): ThumbnailEditUiState =
        copy(colorPickTarget = if (colorPickTarget == target) null else target)

    fun selectLayer(index: Int?): ThumbnailEditUiState =
        copy(selectedLayerIndex = index, isBackgroundSelected = false, colorPickTarget = null)

    fun selectBackground(): ThumbnailEditUiState =
        copy(selectedLayerIndex = null, isBackgroundSelected = true, colorPickTarget = null)

    /**
     * 되돌리기·다시하기로 문서가 바뀐 뒤. 그림이 늘거나 줄거나 순서가 바뀌었으면 고른 자리가 다른
     * 그림을 가리키므로 푼다. 자리가 그대로면 고른 채로 둔다.
     */
    fun withRestoredDocument(restored: ThumbnailEditDocument): ThumbnailEditUiState {
        val sameLayers = document.imageLayers.map { it.imageFileNameWithExt } ==
            restored.imageLayers.map { it.imageFileNameWithExt }
        return if (sameLayers) this else copy(selectedLayerIndex = null)
    }

    fun withRecentColor(argb: Int): ThumbnailEditUiState = copy(recentColors = recentColors.withRecentColor(argb))

    companion object {

        fun initial() = ThumbnailEditUiState(
            isLoading = true,
            isSaving = false,
            isSavingToDevice = false,
            isPlaylist = false,
            hasSavedChange = false,
            canRestoreOriginal = true,
            tool = null,
            isToolPanelExpanded = true,
            isStylusDetected = false,
            isStylusOnly = false,
            penStyle = ThumbnailPenStyle(),
            eraserStyle = ThumbnailEraserStyle(),
            selectedLayerIndex = null,
            isBackgroundSelected = false,
            isPenPaletteOpen = false,
            colorPickTarget = null,
            recentColors = emptyList(),
            canUndo = false,
            canRedo = false,
            isDirty = false,
            document = ThumbnailEditDocument.empty(),
            images = emptyMap(),
        )

        fun getMock() = initial().copy(isLoading = false)
    }
}
