package com.kintmin.presentation.ui.ear_training.practice_room

sealed interface PracticeRoomEvent {

    data class ShowToast(val message: String) : PracticeRoomEvent
}
