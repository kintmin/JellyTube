package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailColorTarget
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool

sealed interface ThumbnailEditIntent {

    data object OnClickSave : ThumbnailEditIntent

    /** 보이는 썸네일은 그대로 두고 편집만 남긴다. [isExiting] 이면 남긴 뒤 화면을 닫는다. */
    data class OnSaveDraft(val isExiting: Boolean) : ThumbnailEditIntent

    /** 지금 화면의 편집 결과를 기기의 사진으로 남긴다. 앱의 썸네일은 바뀌지 않는다. */
    data object OnClickSaveToDevice : ThumbnailEditIntent

    data object OnConfirmRevert : ThumbnailEditIntent

    data class OnClickTool(val tool: ThumbnailTool) : ThumbnailEditIntent

    /** 도구를 풀고 보기 상태로 돌아간다. */
    data object OnClickMove : ThumbnailEditIntent

    /** 캔버스에 펜이 닿았거나, 시스템이 펜으로만 그리게 설정돼 있을 때. */
    data object OnStylusDetected : ThumbnailEditIntent

    data object OnToggleStylusOnly : ThumbnailEditIntent

    /** 캔버스에 손가락이나 펜이 닿았을 때. 도구 패널을 접어 캔버스를 넓게 보인다. */
    data object OnTouchCanvas : ThumbnailEditIntent

    /** 자르는 틀에서 손을 뗐을 때. 끄는 동안이 아니라 이때 한 번만 문서가 바뀐다. */
    data class OnCropped(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) : ThumbnailEditIntent

    /** 획을 다 긋고 손을 뗐을 때. */
    data class OnPenStrokeDrawn(val points: List<ThumbnailPoint>) : ThumbnailEditIntent

    data class OnChangePenStyle(val style: ThumbnailPenStyle) : ThumbnailEditIntent

    /** 지우개로 긋고 손을 뗐을 때. 고른 레이어에만 들어간다. */
    data class OnEraseStrokeDrawn(val points: List<ThumbnailPoint>) : ThumbnailEditIntent

    data class OnChangeEraserStyle(val style: ThumbnailEraserStyle) : ThumbnailEditIntent

    /** 더 담을 수 없는 문서에 그리려 했을 때. 조용히 버리면 왜 남지 않는지 알 수 없다. */
    data object OnStrokeBlocked : ThumbnailEditIntent

    /** 레이어 띠의 '사진'. 상한이면 갤러리를 열지 않고 알린다 — 고른 뒤에 거절하면 고른 수고가 헛것이 된다. */
    data object OnClickAddImage : ThumbnailEditIntent

    /** 갤러리에서 고른 그림. 캔버스 가운데에 새 레이어로 놓인다. */
    data class OnPickImage(val imageData: ByteArray) : ThumbnailEditIntent

    /** 그림 레이어를 옮기거나 크기를 바꾸고 손을 뗐을 때. */
    data class OnLayerTransformed(val index: Int, val dstRect: ThumbnailRect) : ThumbnailEditIntent

    data class OnChangeLayer(val index: Int, val layer: ThumbnailImageLayer) : ThumbnailEditIntent

    /** 슬라이더를 끄는 동안. 끌기 하나가 되돌리기 한 단계다. */
    data class OnSlideLayer(val index: Int, val layer: ThumbnailImageLayer) : ThumbnailEditIntent

    data object OnFinishSlideLayer : ThumbnailEditIntent

    data class OnDeleteLayer(val index: Int) : ThumbnailEditIntent

    /** 쌓인 순서를 바꿀 때. 고른 그림이 [to] 자리로 간다. */
    data class OnMoveLayer(val from: Int, val to: Int) : ThumbnailEditIntent

    /** 캔버스에서 그림을 골랐을 때. 고른 것을 풀려면 null 이다. */
    data class OnSelectLayer(val index: Int?) : ThumbnailEditIntent

    data object OnSelectBackground : ThumbnailEditIntent

    data class OnChangeBackgroundColor(val argb: Int) : ThumbnailEditIntent

    data object OnFinishBackgroundColorChange : ThumbnailEditIntent

    data object OnTogglePenPalette : ThumbnailEditIntent

    data class OnToggleEyedropper(val target: ThumbnailColorTarget) : ThumbnailEditIntent

    /** 스포이드로 손을 뗐을 때. 집은 색이 지금 가리키는 곳에 들어가고 스포이드는 풀린다. */
    data class OnColorPicked(val argb: Int) : ThumbnailEditIntent

    data object OnClickUndo : ThumbnailEditIntent

    data object OnClickRedo : ThumbnailEditIntent
}
