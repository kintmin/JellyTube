package com.kintmin.presentation.ui.device_save_select

sealed interface DeviceSaveSelectEvent {
    data class ShowToast(val message: String) : DeviceSaveSelectEvent
    data class ShowRingtoneTooLong(val audioMediaId: Int) : DeviceSaveSelectEvent
    data class ConfirmRingtoneShare(
        val fileFullPath: String,
        val title: String,
        val artist: String,
    ) : DeviceSaveSelectEvent
}
