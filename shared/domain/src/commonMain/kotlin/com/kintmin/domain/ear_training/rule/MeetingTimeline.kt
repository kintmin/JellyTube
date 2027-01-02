package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.SeaCreature

/** 새로운 생물 [met] 을 만나는 차례. 그림과 소리가 이것으로 때를 맞춘다. 시각은 모두 시작부터 잰 초다. */
class MeetingTimeline(val met: SeaCreature) {

    /** 바뀌기 전의 생물. */
    val previous: SeaCreature = SeaCreature.entries[met.ordinal - 1]

    /** 몸이 부풀며 빛나는 박. 뒤로 갈수록 촘촘하다. */
    val beats: List<Float> = listOf(.15f, .9f, 1.5f, 1.95f, 2.27f, 2.51f, 2.7f, 2.84f)

    /** 몸이 빛 속으로 사라졌다가 새로운 생물로 나타나는 때. */
    val burstAt: Float = 3.2f

    /** 새로운 생물에게서 새 바다가 번지기 시작하는 때. 바다가 그대로면 null 이다. */
    val seaAt: Float? = (burstAt + 1.5f).takeIf { met.sea != previous.sea }

    /** 이름이 나오는 때. 바다까지 바뀌면 바다를 먼저 보여 준다. */
    val nameAt: Float = seaAt?.plus(1.2f) ?: (burstAt + .55f)

    val storyAt: Float = nameAt + .7f

    val endAt: Float = storyAt + .8f
}
