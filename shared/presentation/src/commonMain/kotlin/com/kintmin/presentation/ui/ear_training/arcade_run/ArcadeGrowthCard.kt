package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.sea_creature.SeaCreatureImage
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.extension.lengthText

/** 이번 판에 바다 생물이 [previous] 에서 [growth] 로 자랐다. */
@Composable
internal fun ArcadeGrowthCard(previous: SeaCreatureGrowth, growth: SeaCreatureGrowth, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    val grown = lengthText(growth.lengthMillimeters - previous.lengthMillimeters)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.overlayScrimSoft,
        contentColor = colors.overlayContent,
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (growth.creature == previous.creature) {
                    "이번 판에 $grown 자랐습니다"
                } else {
                    "$grown 자라 새로운 생물을 만났습니다"
                },
                style = MaterialTheme.typography.titleMedium,
            )
            SeaCreatureImage(modifier = Modifier.fillMaxWidth().height(120.dp), creature = growth.creature, isMoving = true)
            SeaCreatureStatus(growth = growth)
        }
    }
}

@Preview
@Composable
private fun ArcadeGrowthCardPreview() {
    JellyTubeTheme {
        ArcadeGrowthCard(previous = SeaCreatureGrowth(lengthMillimeters = 88), growth = SeaCreatureGrowth(lengthMillimeters = 104))
    }
}
