package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import com.kintmin.domain.ear_training.model.ConfusedPair

sealed interface WrongAnswerNoteIntent {

    /** [pair] 의 두 소리 가운데 [choice] 번째를 듣거나, 울리고 있으면 멈춘다. */
    data class OnClickSound(val pair: ConfusedPair, val choice: Int) : WrongAnswerNoteIntent

    /** 화면이 가려졌다. */
    data object OnStop : WrongAnswerNoteIntent
}
