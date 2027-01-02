package com.kintmin.domain.ear_training.model

/**
 * 트레이닝이 지금 어디까지 왔는지. 통과하지 않은 과는 [progresses] 에 없다. [dailyTasks] 는 오늘 남은 연습이고, [doneDailyTaskCount] 는
 * 오늘 이미 마친 연습의 수다.
 */
data class Training(
    val progresses: Map<EarLesson, LessonProgress>,
    val confusedPairs: List<ConfusedPair>,
    val dailyTasks: List<TrainingTask>,
    val doneDailyTaskCount: Int,
)
