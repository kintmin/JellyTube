package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text

private val BAR_HEIGHT = 4.dp

/** 지금 생물의 이름과 자란 길이, 다음 생물까지 온 만큼. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeaCreatureStatus(
    growth: SeaCreatureGrowth,
    modifier: Modifier = Modifier,
    accentColor: Color = JellyTubeProgressIndicatorDefaults.color,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = growth.creature.text.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "자란 길이 ${lengthText(growth.lengthMillimeters)}",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
            )
        }
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT),
            progress = { growth.progress },
            color = accentColor,
            // 기본 바탕색은 이 줄이 놓이는 카드의 색과 같아 보이지 않는다.
            trackColor = JellyTubeTheme.colors.overlayContentFaint,
            // 0 이면 채운 쪽과 남은 쪽의 둥근 끝이 맞닿아 홈이 팬다. 두께만큼 겹쳐야 이어져 보인다.
            gapSize = -BAR_HEIGHT,
            drawStopIndicator = {},
        )
        Text(text = growth.goalText, style = MaterialTheme.typography.bodyMedium)
    }
}

private val SeaCreatureGrowth.goalText: String
    get() {
        val next = next
        val untilFullGrown = SeaCreatureGrowth.FULL_GROWN_MILLIMETERS - lengthMillimeters
        return when {
            this == SeaCreatureGrowth() -> "아케이드와 트레이닝에서 맞힐 때마다 자랍니다"
            next != null -> "다음 생물까지 ${lengthText(next.metAtMillimeters - lengthMillimeters)}"
            untilFullGrown > 0 -> "다 자랄 때까지 ${lengthText(untilFullGrown)}"
            else -> "다 자랐습니다"
        }
    }

@Preview
@Composable
private fun SeaCreatureStatusPreview() {
    JellyTubeTheme { SeaCreatureStatus(growth = SeaCreatureGrowth(lengthMillimeters = 73)) }
}
