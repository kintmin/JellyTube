package com.kintmin.presentation.ui.ear_training.custom_practice_edit

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface CustomPracticeEditIntent {

    data class OnChangeName(val name: String) : CustomPracticeEditIntent

    data class OnSelectKind(val kind: SoundKind) : CustomPracticeEditIntent

    data class OnToggleSound(val name: String) : CustomPracticeEditIntent

    data class OnSelectLevel(val level: EarTestLevel) : CustomPracticeEditIntent

    data class OnSelectListenLimit(val limit: Int?) : CustomPracticeEditIntent

    data class OnSelectQuestionCount(val count: Int) : CustomPracticeEditIntent

    data object OnClickSave : CustomPracticeEditIntent, ThrottledIntent
}
