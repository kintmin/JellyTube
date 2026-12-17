package com.kintmin.presentation.ui.device_save_select

import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.presentation.ui.device_save_select.list.DeviceSaveSelectListItemUiState

sealed interface DeviceSaveSelectIntent {
    data class OnChangeSearchText(val searchText: String) : DeviceSaveSelectIntent
    data class OnClickAudioItem(val data: DeviceSaveSelectListItemUiState) : DeviceSaveSelectIntent
    data class OnToggleExportTarget(val target: AudioExportTarget) : DeviceSaveSelectIntent
    data object OnClickClearCheckedItemList : DeviceSaveSelectIntent
    data object OnClickSaveToDevice : DeviceSaveSelectIntent
}
