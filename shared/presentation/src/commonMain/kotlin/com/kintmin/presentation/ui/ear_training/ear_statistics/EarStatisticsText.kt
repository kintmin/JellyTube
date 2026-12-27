package com.kintmin.presentation.ui.ear_training.ear_statistics

import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.SoundStatistics
import com.kintmin.domain.ear_training.model.WeeklyAnswers
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.extension.withDirectionParticle
import com.kintmin.presentation.ui.ear_training.training.missTextOf
import com.kintmin.presentation.ui.ear_training.training.nameOf
import kotlin.math.roundToInt

/** 가장 자주 잘못 들은 것. */
internal val EarStatistics.confusionText: String
    get() {
        val misses = sounds.flatMap { sound -> sound.missCounts.map { (chosen, count) -> Triple(sound.answer, chosen, count) } }
        val (heard, chosen, count) = misses.maxByOrNull { it.third } ?: return "잘못 들은 소리가 없습니다."
        val tiedCount = misses.count { it.third == count } - 1
        val rankText = if (tiedCount == 0) "가장 자주 헷갈렸습니다." else "똑같이 ${count}번 헷갈린 것이 ${tiedCount}개 더 있습니다."
        return "${kind.questions.missTextOf(heard, chosen, count)}. $rankText"
    }

internal val SoundStatistics.hitCount: Int get() = chosenCounts[answer] ?: 0

internal val SoundStatistics.missCounts: Map<String, Int> get() = chosenCounts - answer

/** 화면 낭독기가 한 줄로 읽을 글. */
internal fun SoundStatistics.spokenTextIn(questions: LessonQuestions): String {
    val misses = missCounts.entries.sortedByDescending { it.value }
        .joinToString("") { (chosen, count) -> ", ${questions.nameOf(chosen).withDirectionParticle()} ${count}번 답함" }
    return "${questions.nameOf(answer)} ${chosenCounts.values.sum()}번 중 ${hitCount}번 맞힘$misses"
}

internal val SoundStatistics.elapsedText: String
    get() {
        val tenths = (medianElapsedMillis + 50) / 100
        return "${tenths / 10}.${tenths % 10}초"
    }

internal val WeeklyAnswers.weekText: String get() = if (weeksAgo == 0) "이번 주" else "${weeksAgo}주 전"

/** 답하지 않은 주에는 비율이 없다. */
internal val WeeklyAnswers.hitPercent: Int? get() = if (answerCount == 0) null else (correctCount * 100f / answerCount).roundToInt()
