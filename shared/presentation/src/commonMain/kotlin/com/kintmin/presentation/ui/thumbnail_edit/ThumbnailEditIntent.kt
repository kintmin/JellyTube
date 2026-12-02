package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool

sealed interface ThumbnailEditIntent {

    data object OnClickSave : ThumbnailEditIntent

    /** 같은 도구를 다시 고르면 해제한다. 보기만 하는 상태로 돌아가는 길이다. */
    data class OnSelectTool(val tool: ThumbnailTool?) : ThumbnailEditIntent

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

    data object OnClickUndo : ThumbnailEditIntent

    data object OnClickRedo : ThumbnailEditIntent
}
