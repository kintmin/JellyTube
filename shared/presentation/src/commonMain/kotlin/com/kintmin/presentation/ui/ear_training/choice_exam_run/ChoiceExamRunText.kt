package com.kintmin.presentation.ui.ear_training.choice_exam_run

import com.kintmin.presentation.extension.withObjectParticle
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.kindName
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.statusTitle
import com.kintmin.presentation.ui.ear_training.training.nameOf
import com.kintmin.presentation.ui.ear_training.training.stageNameOf
import com.kintmin.presentation.ui.ear_training.training.text

internal fun choiceExamNameOf(stage: Int): String = "${stageNameOf(stage)} 시험"

internal val ChoiceExamRunUiState.statusTitle: String
    get() = when {
        current.asked.state.phase != Phase.READY -> current.asked.statusTitle
        startsKind -> "${current.lesson.questions.kindName} ${questions.count { it.lesson == current.lesson }}문제"
        else -> "${answeredCount + 1}번째 문제"
    }

internal val ChoiceExamRunUiState.statusDescription: String
    get() = when {
        current.asked.state.phase != Phase.READY -> "답을 고르고 ${proceedText.withObjectParticle()} 누르세요."
        !startsKind -> "멈춘 곳부터 이어서 풉니다. 소리는 처음부터 들려줍니다."
        answeredCount == 0 -> "${current.lesson.text.task}\n한 번만 들려주고, 채점은 ${questions.size}문제를 모두 푼 뒤에 합니다."
        else -> current.lesson.text.task
    }

/** 답하는 동안 버튼에 적는 글. */
internal val ChoiceExamRunUiState.proceedText: String get() = if (answeredCount == questions.lastIndex) "결과 보기" else "다음"

internal val ChoiceExamRunUiState.resultText: String
    get() {
        val bestText = when {
            previousBest == 0 -> null
            score > previousBest -> "지금까지 가장 높은 점수입니다."
            else -> "최고 점수는 ${previousBest}점입니다."
        }
        return listOfNotNull("${questions.size}문제 중 ${correctCount}개를 맞혔습니다.", bestText).joinToString(" ")
    }

/** 틀린 [misses] 를 오답노트에도 담았는지. 보기가 첫째와 둘째라는 자리뿐인 문제는 견줄 두 소리가 없어 담기지 않는다. */
internal fun noteTextOf(misses: List<ExamQuestion>): String? {
    val (outside, inside) = misses.map { it.lesson.questions }.partition { it.soundKind == null }
    return when {
        inside.isEmpty() -> null
        outside.isEmpty() -> "틀린 소리는 오답노트에도 담았습니다."
        else -> "${outside.first().kindName.withObjectParticle()} 뺀 소리는 오답노트에도 담았습니다."
    }
}

internal val ExamQuestion.answerText: String
    get() {
        val names = asked.answerNames
        return "정답: ${lesson.questions.nameOf(names.answer)}\n고른 답: ${lesson.questions.nameOf(names.chosen)}"
    }
