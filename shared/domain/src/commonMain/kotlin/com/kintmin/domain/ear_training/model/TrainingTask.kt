package com.kintmin.domain.ear_training.model

/** 트레이닝에서 한 번에 푸는 것. */
sealed interface TrainingTask {

    val lesson: EarLesson
    val mode: EarTrainingMode

    /** 과를 배워 통과하기. */
    data class Lesson(override val lesson: EarLesson) : TrainingTask {
        override val mode get() = EarTrainingMode.LESSON
    }

    /** 통과한 과를 잊지 않게 되짚기. */
    data class Review(override val lesson: EarLesson) : TrainingTask {
        override val mode get() = EarTrainingMode.REVIEW
    }

    /** [lesson] 의 보기 가운데 헷갈린 두 소리 [choices] 만 가리기. */
    data class Pair(override val lesson: EarLesson, val choices: List<String>) : TrainingTask {
        override val mode get() = EarTrainingMode.CONFUSED_PAIR
    }

    companion object {
        /** 나눠 저장한 것을 되돌린다. 트레이닝에서 푼 것이 아니면 null 이다. [choices] 는 [Pair] 에만 쓴다. */
        fun of(mode: EarTrainingMode, lesson: EarLesson, choices: List<String>): TrainingTask? = when (mode) {
            EarTrainingMode.LESSON -> Lesson(lesson)
            EarTrainingMode.REVIEW -> Review(lesson)
            EarTrainingMode.CONFUSED_PAIR -> Pair(lesson, choices)
            EarTrainingMode.ARCADE_MIX,
            EarTrainingMode.ARCADE_GAME,
            EarTrainingMode.CHOICE_EXAM,
            EarTrainingMode.CUSTOM_PRACTICE,
            -> null
        }
    }
}
