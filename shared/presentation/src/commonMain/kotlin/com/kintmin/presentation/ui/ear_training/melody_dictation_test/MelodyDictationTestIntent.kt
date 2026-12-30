package com.kintmin.presentation.ui.ear_training.melody_dictation_test


sealed interface MelodyDictationTestIntent {

    data class OnSelectBar(val bar: Int) : MelodyDictationTestIntent

    /** 옮기지 않고 눌렀다 뗐다. 이미 그 음이 있으면 지운다. */
    data class OnTapCell(val cell: Int, val step: Int) : MelodyDictationTestIntent

    /** 누른 채 위아래로 옮겨 [step] 에서 뗐다. null 이면 비운다. */
    data class OnPlaceNote(val cell: Int, val step: Int?) : MelodyDictationTestIntent
}
