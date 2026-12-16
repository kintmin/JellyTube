package com.kintmin.presentation.ui.setting.device_save_select

import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.presentation.ui.setting.device_save_select.list.SettingDeviceSaveSelectListItemUiState

data class SettingDeviceSaveSelectUiState(
    /** null 이면 아직 불러오는 중이다. 빈 목록과 갈라야 빈 화면이 먼저 깜빡이지 않는다. */
    val audioMediaList: List<SettingDeviceSaveSelectListItemUiState>? = null,
    /** [audioMediaList] 를 검색어로 걸렀는지. 화면의 검색어는 거르기보다 먼저 바뀌므로 빈 화면 문구는 이것으로 고른다. */
    val isFilteredBySearch: Boolean = false,
    val checkedItemCount: Int = 0,
    val selectedTargetList: List<AudioExportTarget> = DEFAULT_TARGET_LIST,
    val isSaving: Boolean = false,
) {
    val isSaveEnabled: Boolean get() = !isSaving && checkedItemCount > 0 && selectedTargetList.isNotEmpty()

    companion object {

        val DEFAULT_TARGET_LIST = listOf(AudioExportTarget.ALARM)

        fun getMock() = SettingDeviceSaveSelectUiState(
            audioMediaList = SettingDeviceSaveSelectListItemUiState.getMockList(),
            checkedItemCount = SettingDeviceSaveSelectListItemUiState.getMockList().count { it.isChecked },
        )
    }
}

/** 용도 선택 칩에 표시할 이름. */
internal val AudioExportTarget.displayName: String
    get() = when (this) {
        AudioExportTarget.ALARM -> "알람음"
        AudioExportTarget.NOTIFICATION -> "알림음"
        AudioExportTarget.RINGTONE -> "벨소리"
    }
