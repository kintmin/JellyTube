package com.kintmin.presentation.ui.ear_training.common.question

import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent

/** 답을 고르는 자리에서 누른 것. */
sealed interface AnswerIntent {

    data class OnClickChoice(val index: Int) : AnswerIntent

    data class OnClickKey(val key: Int) : AnswerIntent

    data class OnClickChord(val chord: ProgressionChord) : AnswerIntent

    data class OnClickSlot(val index: Int) : AnswerIntent

    data class OnClickCell(val hit: RhythmHit) : AnswerIntent

    data class OnEditMelody(val intent: MelodyDictationTestIntent) : AnswerIntent
}
