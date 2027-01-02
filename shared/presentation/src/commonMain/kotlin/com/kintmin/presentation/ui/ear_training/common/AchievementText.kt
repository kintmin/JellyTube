package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.BadgeGoal
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.presentation.ui.ear_training.training.label
import com.kintmin.presentation.ui.ear_training.training.stageNameOf

/** [condition] 은 무엇을 하면 받는지, [unit] 은 값을 세는 말이다. */
internal data class AchievementText(val name: String, val condition: String, val unit: String)

internal val Achievement.text: AchievementText
    get() = when (this) {
        Achievement.ARCADE_DEPTH ->
            AchievementText("깊은 잠수", "아케이드의 '섞어서 한 판'에서 깊이 내려가면 받습니다.", unit = "m")
        Achievement.ARCADE_HIT_STREAK ->
            AchievementText("숨 참기", "아케이드 한 판에서 틀리지 않고 이어 맞히면 받습니다.", unit = "문제")
        Achievement.EVERY_GAME_DEPTH ->
            AchievementText("모든 물길", "아케이드의 '하나만 골라서'에 있는 게임에서 모두 깊이 내려가면 받습니다.", unit = "m")
        Achievement.PRACTICE_STREAK ->
            AchievementText("날마다", "아케이드나 트레이닝을 하루도 거르지 않고 이어서 하면 받습니다.", unit = "일")
        Achievement.CORRECT_ANSWERS ->
            AchievementText("티끌 모아 고래", "아케이드와 트레이닝에서 맞힌 답이 쌓이면 받습니다.", unit = "개")
        Achievement.SOLVED_PAIRS ->
            AchievementText("헷갈림 정리", "오답노트에 담긴 짝을 익혀 노트에서 빼면 받습니다.", unit = "짝")
        Achievement.INTERVAL_EAR -> earText(EarLessonTrack.INTERVAL)
        Achievement.CHORD_EAR -> earText(EarLessonTrack.CHORD)
        Achievement.DEGREE_EAR -> earText(EarLessonTrack.DEGREE)
        Achievement.HARMONY_EAR -> earText(EarLessonTrack.HARMONY)
        Achievement.RHYTHM_EAR -> earText(EarLessonTrack.RHYTHM)
        Achievement.MELODY_EAR -> earText(EarLessonTrack.MELODY)
    }

private fun earText(track: EarLessonTrack) = AchievementText(
    name = "${track.label}의 귀",
    condition = "트레이닝의 ${track.label} 과를 그 수준까지 모두 통과하면 받습니다.",
    unit = "과",
)

/** 갈래의 업적은 [level] 이 과의 수준이다. */
internal fun Achievement.levelText(level: Int): String = if (track == null) grouped(level) + text.unit else stageNameOf(level)

internal val Badge.title: String get() = "${achievement.text.name} ${achievement.levelText(level)}"

internal val BadgeGoal.progressText: String get() = "${grouped(current)}/${grouped(target)}${badge.achievement.text.unit}"

/** 세 자리마다 쉼표를 넣는다. */
internal fun grouped(number: Int): String = number.toString().reversed().chunked(3).joinToString(",").reversed()
