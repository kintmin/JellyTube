package com.kintmin.presentation.ui.melody_edit.song_picker

data class MelodySongPickerUiState(
    /** null 이면 아직 불러오는 중이다. */
    val songList: List<Song>? = null,
    val searchText: String = "",
) {
    data class Song(
        val id: Int,
        val name: String,
        val artist: String,
        val playTime: String,
        val imageFileFullPath: String?,
    )
}
