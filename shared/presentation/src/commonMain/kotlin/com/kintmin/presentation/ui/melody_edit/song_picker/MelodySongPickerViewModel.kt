package com.kintmin.presentation.ui.melody_edit.song_picker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.melody_studio.usecase.FetchMelodySongCandidatesFlowUseCase
import com.kintmin.presentation.extension.matchKorean
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.melody_edit.navigation.MelodyEditScreenRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MelodySongPickerViewModel(
    savedStateHandle: SavedStateHandle,
    fetchMelodySongCandidatesFlowUseCase: FetchMelodySongCandidatesFlowUseCase,
) : ViewModel() {

    private val searchText = MutableStateFlow("")

    val uiState: StateFlow<MelodySongPickerUiState> = combine(
        fetchMelodySongCandidatesFlowUseCase(savedStateHandle.toRoute<MelodyEditScreenRoute>().projectId),
        searchText,
    ) { songs, keyword ->
        MelodySongPickerUiState(
            songList = songs.filter { it.name.matchKorean(keyword) }.map { it.toSong() },
            searchText = keyword,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MelodySongPickerUiState())

    fun changeSearchText(text: String) {
        searchText.value = text
    }

    private fun AudioMedia.toSong() = MelodySongPickerUiState.Song(
        id = id,
        name = name,
        artist = artist,
        playTime = playbackDuration?.to_hh_colon_mm_colon_ss().orEmpty(),
        imageFileFullPath = displayImageFileFullPath,
    )
}
