package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge

/** 이번에 받은 뱃지. */
@Composable
internal fun NewBadgesView(badges: List<Badge>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "새 뱃지를 받았습니다", style = MaterialTheme.typography.titleMedium)
        badges.forEach { badge ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AchievementMedal(
                    modifier = Modifier.size(44.dp),
                    achievement = badge.achievement,
                    earnedLevels = badge.achievement.levels.filter { it <= badge.level }.toSet(),
                )
                Text(text = badge.title, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Preview
@Composable
private fun NewBadgesViewPreview() {
    JellyTubeTheme {
        NewBadgesView(badges = listOf(Badge(Achievement.ARCADE_DEPTH, 20), Badge(Achievement.CORRECT_ANSWERS, 1_000)))
    }
}
