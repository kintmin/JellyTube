package com.kintmin.domain.ear_training.model

/**
 * 아케이드에서 이어 묻는 문제들. [questions] 는 [lesson] 이 묻는 것 가운데 견줄 만한 것만 추린 것이고, 답은 [lesson] 의 기록으로
 * 남는다. [keepsTonic] 이면 스테이지가 끝날 때까지 으뜸음의 높이가 같다.
 */
data class ArcadeStage(
    val lesson: EarLesson,
    val questions: LessonQuestions,
    val keepsTonic: Boolean = false,
) {
    val game: ArcadeGame = requireNotNull(questions.game) { "아케이드에서 묻지 않는 것이다: $questions" }
}
