package com.kintmin.domain.ear_training.model

/** [badge] 를 받기까지 온 만큼. */
data class BadgeGoal(val badge: Badge, val current: Int, val target: Int) {
    val isReached: Boolean get() = current >= target
}
