package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.model.PracticeStreak
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank

private const val TANK_RATIO = 1.9f

/** 지금 함께하는 바다 생물과 해낸 것. 아직 읽지 못했으면([growth] 가 null) 어느 바다인지 몰라 자리만 비워 둔다. */
@Composable
internal fun SeaCreatureCard(
    growth: SeaCreatureGrowth?,
    achievements: AchievementStatus?,
    onClick: (SeaCreatureGrowth) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        onClick = { growth?.let(onClick) },
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(TANK_RATIO)) {
            if (growth != null) SeaCreatureTank(modifier = Modifier.fillMaxSize(), growth = growth)
        }
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp).alpha(if (growth == null) 0f else 1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SeaCreatureStatus(growth = growth ?: SeaCreatureGrowth())
                if (achievements != null) AchievementLine(achievements)
            }
            Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

/** 이어서 연습한 날과 받은 뱃지. 아직 없는 것은 적지 않는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AchievementLine(achievements: AchievementStatus) {
    val texts = listOfNotNull(
        achievements.streak.text,
        achievements.earnedBadges.size.takeIf { it > 0 }?.let { "뱃지 ${it}개" },
    )
    if (texts.isEmpty()) return
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        texts.forEach { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
    }
}

private val PracticeStreak.text: String?
    get() = when {
        days > 0 && !isTodayDone -> "오늘 연습하면 ${days + 1}일째"
        days > 1 -> "${days}일째 이어서 연습"
        else -> null
    }

private val previewAchievements = AchievementStatus(
    streak = PracticeStreak(days = 3, longestDays = 3, isTodayDone = true),
    correctCount = 412,
    goals = emptyList(),
    earnedBadges = listOf(EarnedBadge(Badge(Achievement.PRACTICE_STREAK, level = 3), earnedAtMillis = 0)),
)

@Preview
@Composable
private fun SeaCreatureCardPreview() {
    JellyTubeTheme {
        SeaCreatureCard(growth = SeaCreatureGrowth(lengthMillimeters = 73), achievements = previewAchievements, onClick = {})
    }
}

@Preview
@Composable
private fun AchievementLinePreview() {
    JellyTubeTheme { AchievementLine(previewAchievements) }
}
