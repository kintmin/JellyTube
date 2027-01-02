package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.PracticeStreak
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.sea_creature.ApproachingCreature
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank

/** 더 높이면 오답노트가 첫 화면 밖으로 밀린다. */
private const val TANK_RATIO = 2.4f

/** 지금 함께하는 바다 생물과 이어서 연습한 날. 아직 읽지 못했으면([growth] 가 null) 어느 바다인지 몰라 자리만 비워 둔다. */
@Composable
internal fun SeaCreatureCard(
    growth: SeaCreatureGrowth?,
    streak: PracticeStreak?,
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
            if (growth != null) {
                SeaCreatureTank(modifier = Modifier.fillMaxSize(), growth = growth)
                ApproachingCreature(growth)
            }
        }
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp).alpha(if (growth == null) 0f else 1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeaCreatureStatus(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                growth = growth ?: SeaCreatureGrowth(),
                note = streak?.text,
            )
            Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Preview
@Composable
private fun SeaCreatureCardPreview() {
    JellyTubeTheme {
        SeaCreatureCard(
            growth = SeaCreatureGrowth(lengthMillimeters = 231),
            streak = PracticeStreak(days = 3, longestDays = 3, isTodayDone = false),
            onClick = {},
        )
    }
}
