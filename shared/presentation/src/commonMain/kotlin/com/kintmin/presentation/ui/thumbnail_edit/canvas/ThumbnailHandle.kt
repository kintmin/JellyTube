package com.kintmin.presentation.ui.thumbnail_edit.canvas

/** 사각형을 끄는 자리. 네 변과 네 모서리다. */
enum class ThumbnailHandle {
    Left,
    Top,
    Right,
    Bottom,
    TopLeft,
    TopRight,
    BottomLeft,
    BottomRight;

    val movesLeftEdge: Boolean get() = this == Left || this == TopLeft || this == BottomLeft
    val movesRightEdge: Boolean get() = this == Right || this == TopRight || this == BottomRight
    val movesTopEdge: Boolean get() = this == Top || this == TopLeft || this == TopRight
    val movesBottomEdge: Boolean get() = this == Bottom || this == BottomLeft || this == BottomRight

    /** 두 변을 함께 끄는 자리. 여기서는 비율이 묶인다. */
    val isCorner: Boolean
        get() = (movesLeftEdge || movesRightEdge) && (movesTopEdge || movesBottomEdge)
}
