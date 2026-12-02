package com.kintmin.presentation.ui.thumbnail_edit

sealed interface ThumbnailEditIntent {

    data object OnClickSave : ThumbnailEditIntent
}
