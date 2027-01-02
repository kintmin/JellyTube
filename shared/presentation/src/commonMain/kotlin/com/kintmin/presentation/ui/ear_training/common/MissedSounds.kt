package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.EarTestSound

/** 틀린 문제 하나에서 견줘 들을 정답과 고른 답. */
data class MissedSounds(val answer: MissedSound, val chosen: MissedSound)

/** [text] 는 [sound] 를 부르는 말이다. */
data class MissedSound(val text: String, val sound: EarTestSound)
