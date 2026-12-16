package com.kintmin.presentation.ui.setting.device_save_select

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.AudioMediaExportSummary
import com.kintmin.domain.audio_media.usecase.ExportAudioMediaListToDeviceUseCase
import com.kintmin.domain.audio_media.usecase.FetchVisibleAudioMediaListFlowUseCase
import com.kintmin.presentation.extension.matchKorean
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.platform.device.DeviceSaveFlow
import com.kintmin.presentation.platform.device.deviceSaveFlow
import com.kintmin.presentation.ui.setting.device_save_select.list.toSettingDeviceSaveSelectListItemUiState
import com.kintmin.presentation.ui.setting.device_save_select.navigation.SettingDeviceSaveSelectScreenRoute
import com.kintmin.presentation.util.Debounce
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingDeviceSaveSelectViewModel constructor(
    savedStateHandle: SavedStateHandle,
    fetchVisibleAudioMediaListFlowUseCase: FetchVisibleAudioMediaListFlowUseCase,
    private val exportAudioMediaListToDeviceUseCase: ExportAudioMediaListToDeviceUseCase,
) : ViewModel() {

    private val isRingtoneShareFlow = deviceSaveFlow == DeviceSaveFlow.RingtoneShareSheet

    private val eventChannel = Channel<SettingDeviceSaveSelectEvent>(capacity = 8)
    val eventFlow = eventChannel.receiveAsFlow()

    private val checkedItemIdList = MutableStateFlow(
        listOfNotNull(savedStateHandle.toRoute<SettingDeviceSaveSelectScreenRoute>().preselectedMediaId),
    )
    private val selectedTargetList = MutableStateFlow(SettingDeviceSaveSelectUiState.DEFAULT_TARGET_LIST)
    private val isSaving = MutableStateFlow(false)
    private val searchText = MutableStateFlow("")

    private val changeSearchTextDebounce = Debounce(200L)

    private val audioMediaListFlow: StateFlow<List<AudioMedia>?> = fetchVisibleAudioMediaListFlowUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiState: StateFlow<SettingDeviceSaveSelectUiState> = combine(
        audioMediaListFlow,
        checkedItemIdList,
        searchText,
        selectedTargetList,
        isSaving,
    ) { audioMediaList, checkedIds, keyword, targetList, isSavingNow ->
        SettingDeviceSaveSelectUiState(
            audioMediaList = audioMediaList
                ?.filter { it.name.matchKorean(keyword) }
                ?.map { it.toSettingDeviceSaveSelectListItemUiState(isChecked = it.id in checkedIds) },
            isFilteredBySearch = keyword.isNotEmpty(),
            checkedItemCount = checkedIds.size,
            selectedTargetList = targetList,
            isSaving = isSavingNow,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingDeviceSaveSelectUiState())

    private val intents = Channel<SettingDeviceSaveSelectIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingDeviceSaveSelectIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingDeviceSaveSelectIntent) {
        when (intent) {
            is SettingDeviceSaveSelectIntent.OnChangeSearchText -> changeSearchText(intent.searchText)
            is SettingDeviceSaveSelectIntent.OnClickAudioItem -> checkItem(intent.data.id)
            is SettingDeviceSaveSelectIntent.OnToggleExportTarget -> toggleExportTarget(intent.target)
            SettingDeviceSaveSelectIntent.OnClickClearCheckedItemList -> checkedItemIdList.update { emptyList() }
            SettingDeviceSaveSelectIntent.OnClickSaveToDevice -> saveCheckedItemListToDevice()
        }
    }

    private fun changeSearchText(newSearchText: String) {
        viewModelScope.launch {
            changeSearchTextDebounce {
                searchText.update { newSearchText }
            }
        }
    }

    private fun checkItem(audioMediaId: Int) {
        checkedItemIdList.update {
            when {
                it.contains(audioMediaId) -> it - audioMediaId
                isRingtoneShareFlow -> listOf(audioMediaId)
                else -> it + audioMediaId
            }
        }
    }

    private fun toggleExportTarget(target: AudioExportTarget) {
        selectedTargetList.update {
            if (it.contains(target)) it - target else it + target
        }
    }

    private fun requestRingtoneShare() {
        val audioMedia = audioMediaListFlow.value.orEmpty().firstOrNull { it.id in checkedItemIdList.value } ?: return
        val event = if (audioMedia.fitsRingtoneLength) {
            SettingDeviceSaveSelectEvent.ConfirmRingtoneShare(
                fileFullPath = audioMedia.playbackLocation,
                title = audioMedia.name,
                artist = audioMedia.artist,
            )
        } else {
            SettingDeviceSaveSelectEvent.ShowRingtoneTooLong(audioMedia.id)
        }
        viewModelScope.launch { eventChannel.send(event) }
    }

    private fun saveCheckedItemListToDevice() {
        if (isRingtoneShareFlow) {
            requestRingtoneShare()
            return
        }
        if (isSaving.value) return

        val targetIdList = checkedItemIdList.value
        val targetList = selectedTargetList.value
        if (targetIdList.isEmpty() || targetList.isEmpty()) return

        val exportTargetMediaList = audioMediaListFlow.value.orEmpty().filter { it.id in targetIdList }
        if (exportTargetMediaList.isEmpty()) return

        viewModelScope.launch {
            isSaving.value = true
            exportAudioMediaListToDeviceUseCase(exportTargetMediaList, targetList)
                .onSuccess { summary ->
                    checkedItemIdList.update { emptyList() }
                    eventChannel.send(SettingDeviceSaveSelectEvent.ShowToast(summary.toMessage()))
                }
                .onFailure { throwable ->
                    eventChannel.send(
                        SettingDeviceSaveSelectEvent.ShowToast(
                            throwable.message ?: "기기에 저장하지 못했습니다.",
                        )
                    )
                }
            isSaving.value = false
        }
    }
}

private fun AudioMediaExportSummary.toMessage(): String = buildList {
    if (exportedCount > 0) add("${exportedCount}개를 기기에 저장했습니다.")
    if (alreadyExportedCount > 0) add("${alreadyExportedCount}개는 이미 저장되어 있습니다.")
    if (failedCount > 0) add("${failedCount}개는 저장하지 못했습니다.")
}.joinToString("\n").ifBlank { "저장할 음원이 없습니다." }
