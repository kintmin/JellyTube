package com.kintmin.presentation.ui.file_share_receive

sealed interface FileShareReceiveEvent {
    data class ShowToast(val message: String) : FileShareReceiveEvent
}
