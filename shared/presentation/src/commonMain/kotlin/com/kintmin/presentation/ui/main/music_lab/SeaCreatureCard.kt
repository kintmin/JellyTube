package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.PracticeStreak
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.sea_creature.ApproachingCreature
import com.kintmin.presentation.component.sea_creature.RisingGrownPill
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** 더 높이면 오답노트가 첫 화면 밖으로 밀린다. */
private const val TANK_RATIO = 2.4f

/** 돌아온 화면이 자리를 잡은 뒤에 자란다. */
private val BEFORE_GROWING = 350.milliseconds
private const val SLIDE_MILLIS = 900
private const val RISING_MILLIS = 1600
private val BESIDE_CREATURE = BiasAlignment(horizontalBias = .4f, verticalBias = -.3f)

/**
 * 지금 함께하는 바다 생물과 이어서 연습한 날. 아직 읽지 못했으면([growth] 가 null) 어느 바다인지 몰라 자리만 비워 둔다. 다녀온 사이에
 * 자랐으면 그만큼 막대가 밀린다.
 */
@Composable
internal fun SeaCreatureCard(
    growth: SeaCreatureGrowth?,
    streak: PracticeStreak?,
    onClick: (SeaCreatureGrowth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownGrowth = growth?.let { shownGrowthOf(it) }
    // 처음 읽었거나 생물이 바뀌었으면 밀지 않는다. 0 에서 차오르거나 뒤로 밀려 보인다.
    val progress by key(shownGrowth?.creature) {
        animateFloatAsState(targetValue = shownGrowth?.progress ?: 0f, animationSpec = tween(SLIDE_MILLIS), label = "growth")
    }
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
            if (growth != null && shownGrowth != null) {
                SeaCreatureTank(modifier = Modifier.fillMaxSize(), growth = growth)
                ApproachingCreature(growth)
                GrownSinceLastVisit(modifier = Modifier.align(BESIDE_CREATURE), growth = growth, shown = shownGrowth)
            }
        }
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp).alpha(if (growth == null) 0f else 1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeaCreatureStatus(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                growth = shownGrowth ?: SeaCreatureGrowth(),
                progress = progress,
                note = streak?.text,
            )
            Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

/**
 * 다녀온 사이에 자랐으면 잠깐 전의 길이였다가 [growth] 가 된다. 생물이 바뀌었으면 막대가 뒤로 밀려 보이므로 처음부터 [growth] 다.
 */
@Composable
private fun shownGrowthOf(growth: SeaCreatureGrowth): SeaCreatureGrowth {
    var length by rememberSaveable { mutableIntStateOf(growth.lengthMillimeters) }
    LaunchedEffect(growth) {
        delay(BEFORE_GROWING)
        length = growth.lengthMillimeters
    }
    return SeaCreatureGrowth(length).takeIf { it.creature == growth.creature } ?: growth
}

/** [shown] 이 [growth] 가 되는 때에 자란 만큼이 떠오른다. */
@Composable
private fun GrownSinceLastVisit(growth: SeaCreatureGrowth, shown: SeaCreatureGrowth, modifier: Modifier = Modifier) {
    val grown = remember(growth) { growth.lengthMillimeters - shown.lengthMillimeters }
    val risen = remember(growth) { Animatable(0f) }
    LaunchedEffect(growth, shown) {
        if (grown > 0 && shown == growth) risen.animateTo(1f, tween(RISING_MILLIS))
    }
    RisingGrownPill(modifier = modifier, millimeters = grown, progress = { risen.value })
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

@Preview
@Composable
private fun GrownSinceLastVisitPreview() {
    JellyTubeTheme { GrownSinceLastVisit(growth = SeaCreatureGrowth(243), shown = SeaCreatureGrowth(231)) }
}
