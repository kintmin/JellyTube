package com.kintmin.presentation.ui.setting.file_share_receive

sealed interface SettingFileShareReceiveEvent {
    data class ShowToast(val message: String) : SettingFileShareReceiveEvent
}
