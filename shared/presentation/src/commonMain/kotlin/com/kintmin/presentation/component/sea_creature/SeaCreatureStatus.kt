package com.kintmin.presentation.component.sea_creature

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.component.ProgressBar
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text

private const val SLIDE_MILLIS = 900

/** [note] 는 다음 목표 옆에 덧붙이는 글이다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeaCreatureStatus(
    growth: SeaCreatureGrowth,
    modifier: Modifier = Modifier,
    accentColor: Color = JellyTubeProgressIndicatorDefaults.color,
    note: String? = null,
) {
    val progress by animateFloatAsState(targetValue = growth.progress, animationSpec = tween(SLIDE_MILLIS), label = "growth")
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
        ProgressBar(modifier = Modifier.fillMaxWidth(), progress = progress, color = accentColor)
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = growth.goalText, style = MaterialTheme.typography.bodyMedium)
            if (note != null) Text(text = note, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

internal val SeaCreatureGrowth.goalText: String
    get() {
        val next = next
        val untilFullGrown = SeaCreatureGrowth.FULL_GROWN_MILLIMETERS - lengthMillimeters
        return when {
            this == SeaCreatureGrowth() -> "아케이드와 트레이닝에서 맞히면 자랍니다"
            next != null -> "다음 생물까지 ${lengthText(next.metAtMillimeters - lengthMillimeters)}"
            untilFullGrown > 0 -> "다 자랄 때까지 ${lengthText(untilFullGrown)}"
            else -> "다 자랐습니다"
        }
    }

@Preview
@Composable
private fun SeaCreatureStatusPreview() {
    JellyTubeTheme { SeaCreatureStatus(growth = SeaCreatureGrowth(lengthMillimeters = 73), note = "오늘 하면 4일째") }
}
