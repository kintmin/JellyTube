package com.kintmin.presentation.ui.data_migration_share_playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.device_transfer.usecase.FetchShareablePlaylistListFlowUseCase
import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.data_migration_share_playlist.list.toDataMigrationSharePlaylistListItemUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class DataMigrationSharePlaylistViewModel constructor(
    fetchShareablePlaylistListFlowUseCase: FetchShareablePlaylistListFlowUseCase,
) : ViewModel() {

    private val checkedPlaylistIdList = MutableStateFlow(listOf<Int>())

    private val playlistListFlow: StateFlow<List<Playlist>> = fetchShareablePlaylistListFlowUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<DataMigrationSharePlaylistUiState> = combine(
        playlistListFlow,
        checkedPlaylistIdList,
    ) { playlists, checkedIds ->
        DataMigrationSharePlaylistUiState(
            playlistList = playlists.map {
                it.toDataMigrationSharePlaylistListItemUiState(isChecked = it.id in checkedIds)
            },
            // 목록에서 사라진 플레이리스트가 선택에 남아 있으면 보내는 수가 실제와 어긋난다.
            checkedPlaylistIdList = checkedIds.filter { id -> playlists.any { it.id == id } },
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DataMigrationSharePlaylistUiState(),
    )

    private val intents = Channel<DataMigrationSharePlaylistIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: DataMigrationSharePlaylistIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: DataMigrationSharePlaylistIntent) {
        when (intent) {
            is DataMigrationSharePlaylistIntent.OnClickPlaylistItem -> checkItem(intent.playlistId)
            is DataMigrationSharePlaylistIntent.OnDragSelectItems ->
                checkedPlaylistIdList.update { intent.checkedIds.toList() }
            DataMigrationSharePlaylistIntent.OnClickSelectAll -> selectAll()
            DataMigrationSharePlaylistIntent.OnClickClearCheckedList ->
                checkedPlaylistIdList.update { emptyList() }
        }
    }

    private fun checkItem(playlistId: Int) {
        checkedPlaylistIdList.update { if (playlistId in it) it - playlistId else it + playlistId }
    }

    private fun selectAll() {
        val allIds = playlistListFlow.value.map { it.id }
        checkedPlaylistIdList.update { if (it.size == allIds.size) emptyList() else allIds }
    }
}
