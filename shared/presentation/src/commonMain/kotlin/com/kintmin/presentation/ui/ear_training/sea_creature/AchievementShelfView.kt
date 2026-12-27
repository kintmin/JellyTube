package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.BadgeGoal
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.model.PracticeStreak
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.ui.ear_training.common.AchievementMedal
import com.kintmin.presentation.ui.ear_training.common.progressText
import com.kintmin.presentation.ui.ear_training.common.text

private val MEDAL_MIN_WIDTH = 78.dp

/** 업적마다 하나씩 있는 메달. 아직 읽지 못했으면([achievements] 가 null) 자리만 비워 둔다. */
@Composable
internal fun AchievementShelfView(
    achievements: AchievementStatus?,
    onClickAchievement: (Achievement) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .alpha(if (achievements == null) 0f else 1f)
            .padding(horizontal = screenHorizontalMargin, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(text = "업적", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "뱃지 ${achievements?.earnedBadges.orEmpty().size}개",
                style = MaterialTheme.typography.bodyMedium,
                color = JellyTubeTheme.colors.overlayContentSecondary,
            )
        }
        CardGrid(items = Achievement.entries, minCardWidth = MEDAL_MIN_WIDTH) { achievement, modifier ->
            MedalView(
                modifier = modifier,
                achievement = achievement,
                earnedLevels = achievements?.earnedLevelsOf(achievement).orEmpty(),
                nextGoal = achievements?.nextGoalOf(achievement),
                onClick = { if (achievements != null) onClickAchievement(achievement) },
            )
        }
    }
}

/** [nextGoal] 이 null 이면 이 업적의 뱃지를 모두 받은 것이다. */
@Composable
private fun MedalView(
    achievement: Achievement,
    earnedLevels: Set<Int>,
    nextGoal: BadgeGoal?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = "뱃지 ${achievement.levels.size}개 중 ${earnedLevels.size}개 받음" }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AchievementMedal(
            modifier = Modifier.padding(bottom = 8.dp).size(60.dp),
            achievement = achievement,
            earnedLevels = earnedLevels,
        )
        Text(text = achievement.text.name, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        Text(
            text = nextGoal?.progressText ?: "모두 받음",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.overlayContentSecondary,
        )
    }
}

/** 미리보기에 쓰는, 하던 중의 업적. */
internal val previewAchievements = AchievementStatus(
    streak = PracticeStreak(days = 3, longestDays = 3, isTodayDone = true),
    correctCount = 412,
    goals = Achievement.entries.flatMap { achievement ->
        achievement.levels.map { BadgeGoal(Badge(achievement, it), current = achievement.levels.first() * 3 / 2, target = it) }
    },
    earnedBadges = Achievement.entries.filterIndexed { index, _ -> index % 3 != 2 }.map { EarnedBadge(Badge(it, it.levels.first()), 0) },
)

@Preview
@Composable
private fun AchievementShelfViewPreview() {
    JellyTubeTheme { AchievementShelfView(achievements = previewAchievements, onClickAchievement = {}) }
}

@Preview
@Composable
private fun MedalViewPreview() {
    JellyTubeTheme {
        MedalView(
            achievement = Achievement.ARCADE_DEPTH,
            earnedLevels = setOf(10, 20),
            nextGoal = BadgeGoal(Badge(Achievement.ARCADE_DEPTH, 40), current = 24, target = 40),
            onClick = {},
        )
    }
}
