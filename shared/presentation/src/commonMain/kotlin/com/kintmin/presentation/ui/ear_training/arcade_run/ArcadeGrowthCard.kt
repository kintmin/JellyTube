package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.presentation.animation.rememberPlayedSeconds
import com.kintmin.presentation.component.sea_creature.ApproachingCreature
import com.kintmin.presentation.component.sea_creature.GrowingCreatureTank
import com.kintmin.presentation.component.sea_creature.GrowthSummary
import com.kintmin.presentation.component.sea_creature.settledAt

/** 더 높이면 오답노트로 잇는 줄이 첫 화면에서 밀려난다. */
private val TANK_HEIGHT = 112.dp

/** 이번 판에서 맞힌 만큼 바다 생물이 자란다. 자라기 시작할 때 [onStartScene] 으로 낼 소리를 넘긴다. */
@Composable
internal fun ArcadeGrowthCard(timeline: GrowthTimeline, onStartScene: (CueSound) -> Unit, modifier: Modifier = Modifier) {
    val seconds = rememberPlayedSeconds(duration = timeline.settledAt, onStart = { onStartScene(timeline.sound()) })
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = JellyTubeTheme.colors.overlayScrimSoft,
        contentColor = JellyTubeTheme.colors.overlayContent,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(TANK_HEIGHT)) {
                GrowingCreatureTank(
                    modifier = Modifier.fillMaxSize(),
                    timeline = timeline,
                    seconds = seconds,
                    contentPadding = PaddingValues(vertical = 6.dp),
                    hasWater = false,
                )
                ApproachingCreature(timeline.growth)
            }
            GrowthSummary(
                modifier = Modifier.padding(bottom = 12.dp),
                timeline = timeline,
                seconds = seconds,
                horizontalPadding = 16.dp,
            )
        }
    }
}

@Preview
@Composable
private fun ArcadeGrowthCardPreview() {
    val previous = SeaCreatureGrowth(lengthMillimeters = 231)
    val timeline = GrowthTimeline.of(previous, previous.grownBy(12), hitCount = 12) ?: return
    JellyTubeTheme { ArcadeGrowthCard(timeline = timeline, onStartScene = {}) }
}
