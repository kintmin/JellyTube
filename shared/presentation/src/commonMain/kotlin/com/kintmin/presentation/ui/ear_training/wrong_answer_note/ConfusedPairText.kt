package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.presentation.extension.withDirectionParticle
import com.kintmin.presentation.extension.withObjectParticle
import com.kintmin.presentation.ui.ear_training.training.nameOf

/** 무엇을 듣고 무엇으로 몇 번 답했는지. 많이 헷갈린 쪽이 앞이다. */
internal val ConfusedPair.missText: String
    get() = missCounts.entries.sortedByDescending { it.value }.joinToString("\n") { (heard, count) ->
        "${nameOf(heard).withObjectParticle()} 듣고 ${nameOf(choices.first { it != heard }).withDirectionParticle()} ${count}번 답했습니다"
    }

/** 달라진 것의 이름은 '옮김' 처럼 짧은 말이라, 묶지 않으면 문장에 섞여 이름인지 알 수 없다. */
private fun ConfusedPair.nameOf(choice: String): String =
    lesson.questions.nameOf(choice).let { if (lesson.questions is LessonQuestions.MelodyVariations) "'$it'" else it }
