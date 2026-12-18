package com.kintmin.presentation.ui.data_migration_share_audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.device_transfer.usecase.FetchShareableAudioMediaListFlowUseCase
import com.kintmin.presentation.extension.matchKorean
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.data_migration_share_audio.list.toDataMigrationShareAudioListItemUiState
import com.kintmin.presentation.util.Debounce
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DataMigrationShareAudioViewModel constructor(
    fetchShareableAudioMediaListFlowUseCase: FetchShareableAudioMediaListFlowUseCase,
) : ViewModel() {

    private val checkedAudioMediaIdList = MutableStateFlow(listOf<Int>())
    private val searchText = MutableStateFlow("")

    private val changeSearchTextDebounce = Debounce(200L)

    private val audioMediaListFlow: StateFlow<List<AudioMedia>> = fetchShareableAudioMediaListFlowUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<DataMigrationShareAudioUiState> = combine(
        audioMediaListFlow,
        checkedAudioMediaIdList,
        searchText,
    ) { audioMediaList, checkedIds, keyword ->
        DataMigrationShareAudioUiState(
            audioMediaList = audioMediaList
                .filter { it.name.matchKorean(keyword) }
                .map { it.toDataMigrationShareAudioListItemUiState(isChecked = it.id in checkedIds) },
            // 목록에서 사라진 곡이 선택에 남아 있으면 보내는 수가 실제와 어긋난다.
            checkedAudioMediaIdList = checkedIds.filter { id -> audioMediaList.any { it.id == id } },
            isAllChecked = audioMediaList.isNotEmpty() && checkedIds.size == audioMediaList.size,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DataMigrationShareAudioUiState(),
    )

    private val intents = Channel<DataMigrationShareAudioIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: DataMigrationShareAudioIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: DataMigrationShareAudioIntent) {
        when (intent) {
            is DataMigrationShareAudioIntent.OnChangeSearchText -> changeSearchText(intent.searchText)
            is DataMigrationShareAudioIntent.OnClickAudioItem -> checkItem(intent.audioMediaId)
            is DataMigrationShareAudioIntent.OnDragSelectItems ->
                checkedAudioMediaIdList.update { intent.checkedIds.toList() }
            DataMigrationShareAudioIntent.OnClickSelectAll -> selectAll()
            DataMigrationShareAudioIntent.OnClickClearCheckedList ->
                checkedAudioMediaIdList.update { emptyList() }
        }
    }

    private fun changeSearchText(newSearchText: String) {
        viewModelScope.launch {
            changeSearchTextDebounce { searchText.update { newSearchText } }
        }
    }

    private fun checkItem(audioMediaId: Int) {
        checkedAudioMediaIdList.update { if (audioMediaId in it) it - audioMediaId else it + audioMediaId }
    }

    private fun selectAll() {
        val allIds = audioMediaListFlow.value.map { it.id }
        checkedAudioMediaIdList.update { if (it.size == allIds.size) emptyList() else allIds }
    }
}
