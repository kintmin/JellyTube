package com.kintmin.presentation.ui.thumbnail_edit.tool

/** 지금 고른 도구. 고르지 않았으면 보기만 하는 상태라 null 이다. */
enum class ThumbnailTool {
    Crop,
    Pen,
    Erase,
    Layer,
    ;

    val hasSettingsPanel: Boolean get() = this != Crop
}
