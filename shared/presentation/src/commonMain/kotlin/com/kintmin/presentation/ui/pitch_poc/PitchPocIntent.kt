package com.kintmin.presentation.ui.pitch_poc

import com.kintmin.presentation.port.model.PitchPocModel

sealed interface PitchPocIntent {
    data class OnSelectModel(val model: PitchPocModel) : PitchPocIntent
    data object OnClickRun : PitchPocIntent
}
