package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.BadgeGoal
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.ProgressBar
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.common.AchievementMedal
import com.kintmin.presentation.ui.ear_training.common.levelText
import com.kintmin.presentation.ui.ear_training.common.progressText
import com.kintmin.presentation.ui.ear_training.common.text

/** 업적 하나를 무엇을 하면 받는지와, 다음 뱃지까지 온 만큼. */
@Composable
internal fun AchievementDetailSheet(achievement: Achievement, achievements: AchievementStatus, onDismissRequest: () -> Unit) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        AchievementDetailView(achievement = achievement, achievements = achievements)
    }
}

@Composable
internal fun AchievementDetailView(achievement: Achievement, achievements: AchievementStatus) {
    val earnedLevels = achievements.earnedLevelsOf(achievement)
    val contentModifier = Modifier
        .keepScrollInsideSheet()
        .verticalScroll(rememberScrollState())
        .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
    val introduction = @Composable { modifier: Modifier ->
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            AchievementMedal(modifier = Modifier.size(112.dp), achievement = achievement, earnedLevels = earnedLevels)
            Text(
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
                text = achievement.text.name,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(text = achievement.text.condition, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
    }
    val levels = @Composable { modifier: Modifier ->
        val nextGoal = achievements.nextGoalOf(achievement)
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            achievement.levels.forEach { level ->
                BadgeLevelRow(
                    text = achievement.levelText(level),
                    isEarned = level in earnedLevels,
                    goal = nextGoal?.takeIf { it.badge.level == level },
                )
            }
        }
    }
    if (isLandscapeWindow()) {
        Row(
            modifier = contentModifier,
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            introduction(Modifier.weight(1f))
            levels(Modifier.weight(1f))
        }
    } else {
        Column(modifier = contentModifier, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            introduction(Modifier.fillMaxWidth())
            levels(Modifier.fillMaxWidth())
        }
    }
}

/** 뱃지 하나. 다음에 받을 것이면 거기까지 온 만큼([goal])도 보여 준다. */
@Composable
private fun BadgeLevelRow(text: String, isEarned: Boolean, goal: BadgeGoal?, modifier: Modifier = Modifier) {
    val contentColor = if (isEarned || goal != null) MaterialTheme.colorScheme.onSurface else JellyTubeTheme.colors.contentMuted
    Column(modifier = modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isEarned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (isEarned) "받음" else "아직 받지 않음",
                tint = if (isEarned) MaterialTheme.colorScheme.tertiary else contentColor,
            )
            Text(modifier = Modifier.weight(1f), text = text, style = MaterialTheme.typography.bodyLarge, color = contentColor)
            if (goal != null) Text(text = goal.progressText, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
        if (goal != null) ProgressBar(modifier = Modifier.fillMaxWidth(), progress = goal.current.toFloat() / goal.target)
    }
}

@Preview
@Composable
private fun AchievementDetailSheetPreview() {
    JellyTubeTheme {
        AchievementDetailSheet(achievement = Achievement.ARCADE_DEPTH, achievements = previewAchievements, onDismissRequest = {})
    }
}

@Preview
@Composable
private fun AchievementDetailViewPreview() {
    JellyTubeTheme { AchievementDetailView(achievement = Achievement.ARCADE_DEPTH, achievements = previewAchievements) }
}

@Preview
@Composable
private fun BadgeLevelRowPreview() {
    val goal = BadgeGoal(Badge(Achievement.ARCADE_DEPTH, 40), current = 24, target = 40)
    JellyTubeTheme { BadgeLevelRow(text = "40m", isEarned = false, goal = goal) }
}
