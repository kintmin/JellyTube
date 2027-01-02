package com.kintmin.domain.ear_training.model

import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm

/** 문제가 아니라 일어난 일을 알리는 소리. [pcm] 은 악기로 낼 수 없어 계산해 둔 소리이고 [score] 에 얹힌다. */
class CueSound(val score: MelodyScore, val pcm: MelodyPcm? = null)
