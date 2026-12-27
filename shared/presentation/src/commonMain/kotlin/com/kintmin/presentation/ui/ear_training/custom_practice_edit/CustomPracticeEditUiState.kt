package com.kintmin.presentation.ui.ear_training.custom_practice_edit

/** [initial] 은 열었을 때의 것이라 [draft] 와 같으면 고친 것이 없다. 둘 다 null 이면 아직 읽지 못한 것이다. */
data class CustomPracticeEditUiState(
    val isNew: Boolean,
    val initial: CustomPracticeDraft? = null,
    val draft: CustomPracticeDraft? = initial,
) {
    val isChanged: Boolean get() = draft != initial
}
