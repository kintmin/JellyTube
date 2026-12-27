package com.kintmin.presentation.ui.ear_training.lesson

sealed interface LessonIntent {

    /** 이 과의 소리 가운데 [index] 번째를 듣거나, 울리고 있으면 멈춘다. 건반에서 듣는 과는 음계를 차례로 듣는 것 하나다. */
    data class OnClickSound(val index: Int) : LessonIntent

    data class OnClickKey(val key: Int) : LessonIntent

    /** 화면이 가려졌다. */
    data object OnStop : LessonIntent
}
