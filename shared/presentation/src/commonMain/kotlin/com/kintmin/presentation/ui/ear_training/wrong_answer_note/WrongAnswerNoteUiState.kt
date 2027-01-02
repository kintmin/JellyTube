package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.WrongAnswerNote

/** [note] 는 아직 읽지 못했으면 null 이다. [playingChoice] 는 [playingPair] 의 두 소리 가운데 울리고 있는 것의 자리다. */
data class WrongAnswerNoteUiState(
    val note: WrongAnswerNote? = null,
    val playingPair: ConfusedPair? = null,
    val playingChoice: Int? = null,
)
