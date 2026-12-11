package com.kintmin.presentation.ui.my_music_audio_list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.listening_stats.usecase.GetListenedAudioMediaListUseCase
import com.kintmin.presentation.ui.my_music_audio_list.navigation.MyMusicAudioListScreenRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class MyMusicAudioListViewModel constructor(
    savedStateHandle: SavedStateHandle,
    getListenedAudioMediaListUseCase: GetListenedAudioMediaListUseCase,
) : ViewModel() {

    private val kind = savedStateHandle.toRoute<MyMusicAudioListScreenRoute>().kind

    val uiState: StateFlow<MyMusicAudioListUiState> = getListenedAudioMediaListUseCase(kind)
        .map { list ->
            MyMusicAudioListUiState(
                kind = kind,
                isLoading = false,
                items = list.map {
                    MyMusicAudioItemUiState(
                        audioMediaId = it.audioMedia.id,
                        name = it.audioMedia.name,
                        artist = it.audioMedia.artist,
                        imageFileFullPath = it.audioMedia.displayImageFileFullPath,
                        playCount = it.playCount,
                        lastListenedDate = it.lastListenedTime?.date,
                    )
                },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MyMusicAudioListUiState(kind))
}
