package com.kintmin.domain.ear_training.model

/**
 * 뮤직랩에서 답한 문제 하나. [sessionStartedAtMillis] 가 같으면 한 판에서 답한 것이다.
 *
 * [choices] 는 놓였던 보기의 이름이고 [answer] 와 [chosen] 은 그 가운데 정답과 고른 답이다. 여럿을 고르거나 칸을 채우는 문제는
 * [choices] 가 비고, [answer] 와 [chosen] 은 맞혔을 때 서로 같은 글자다. [elapsedMillis] 는 문제가 울리기 시작한 때부터 답할 때까지
 * 걸린 시간이다.
 *
 * 직접 만든 연습에는 [lesson] 이 없고 그 대신 [soundKind] 를 적는다. 과가 있으면 소리의 종류는 과가 말한다.
 */
data class AnsweredQuestion(
    val answeredAtMillis: Long,
    val sessionStartedAtMillis: Long,
    val mode: EarTrainingMode,
    val lesson: EarLesson?,
    val soundKind: SoundKind? = null,
    val choices: List<String>,
    val answer: String,
    val chosen: String,
    val elapsedMillis: Long,
)
