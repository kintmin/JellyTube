package com.kintmin.domain.ear_training.model

import com.kintmin.domain.melody_studio.model.MelodyScore

/** [leadInMs] 전까지는 도를 알려 주는 소리이고 그 뒤가 문제다. */
data class PitchTestSound(val score: MelodyScore, val leadInMs: Long)
