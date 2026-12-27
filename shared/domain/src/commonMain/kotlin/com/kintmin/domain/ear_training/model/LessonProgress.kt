package com.kintmin.domain.ear_training.model

/**
 * 통과한 과가 복습까지 어디에 와 있는지. [daysUntilReview] 는 다음 복습까지 남은 날로, 0 이하면 때가 된 것이고 복습을 다 마쳤으면
 * null 이다.
 */
data class LessonProgress(val passedAtMillis: Long, val reviewCount: Int, val daysUntilReview: Int?) {

    val isReviewDue: Boolean get() = daysUntilReview != null && daysUntilReview <= 0
}
