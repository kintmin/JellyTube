package com.kintmin.presentation.ui.ear_training.custom_practice_edit

import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.CUSTOM_PRACTICE_KINDS
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.musictheory.ChordKind

/** 저장하기 전의 연습. [namesByKind] 는 종류마다 고른 소리의 이름이라, 종류를 바꿨다 돌아와도 고른 것이 남아 있다. */
data class CustomPracticeDraft(
    val name: String,
    val kind: SoundKind = SoundKind.INTERVAL,
    val namesByKind: Map<SoundKind, Set<String>> = CUSTOM_PRACTICE_KINDS.associateWith { it.initialNames },
    val level: EarTestLevel = EarTestLevel.BEGINNER,
    val listenLimit: Int? = null,
    val questionCount: Int = QUESTION_COUNTS.first(),
) {
    val names: Set<String> get() = namesByKind.getValue(kind)

    /** 소리가 하나뿐이면 듣지 않고도 맞힌다. */
    val hasEnoughSounds: Boolean get() = names.size >= MIN_SOUNDS

    val canSave: Boolean get() = name.isNotBlank() && hasEnoughSounds

    companion object {
        private const val MIN_SOUNDS = 2
        val QUESTION_COUNTS = listOf(10, 20, 50)
        val LISTEN_LIMITS = listOf(null, 1, 2)

        fun of(practice: CustomPractice): CustomPracticeDraft {
            val kind = checkNotNull(practice.questions.soundKind)
            val draft = CustomPracticeDraft(name = practice.name, kind = kind)
            return draft.copy(
                namesByKind = draft.namesByKind + (kind to practice.questions.choiceNames.orEmpty().toSet()),
                level = (practice.questions as? LessonQuestions.Intervals)?.level ?: draft.level,
                listenLimit = practice.listenLimit,
                questionCount = practice.questionCount,
            )
        }

        /** 새로 만들 때의 처음 모습. 이름은 [existingNames] 와 겹치지 않는다. */
        fun initial(existingNames: Collection<String>): CustomPracticeDraft =
            CustomPracticeDraft(name = generateSequence(1) { it + 1 }.map { "연습 $it" }.first { it !in existingNames })
    }
}

/** 음정과 화음은 종류가 많아 자주 헷갈리는 셋만 고른 채로 시작한다. */
private val SoundKind.initialNames: Set<String>
    get() = when (this) {
        SoundKind.INTERVAL -> listOf(EarInterval.MAJOR_THIRD, EarInterval.PERFECT_FOURTH, EarInterval.PERFECT_FIFTH).map { it.name }
        SoundKind.CHORD_KIND -> listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DOMINANT_7).map { it.name }
        else -> questions.choiceNames.orEmpty()
    }.toSet()
