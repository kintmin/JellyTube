package com.kintmin.presentation.ui.ear_training.practice_room

import com.kintmin.domain.ear_training.model.CustomPractice

sealed interface PracticeRoomIntent {

    data class OnClickDelete(val practice: CustomPractice) : PracticeRoomIntent

    data object OnConfirmDelete : PracticeRoomIntent

    data object OnDismissDeleteDialog : PracticeRoomIntent
}
