package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.presentation.ui.ear_training.training.missTextOf

/** 무엇을 듣고 무엇으로 몇 번 답했는지. 많이 헷갈린 쪽이 앞이다. */
internal val ConfusedPair.missText: String
    get() = missCounts.entries.sortedByDescending { it.value }.joinToString("\n") { (heard, count) ->
        lesson.questions.missTextOf(heard, chosen = choices.first { it != heard }, count)
    }
