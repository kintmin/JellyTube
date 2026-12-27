package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.extension.lengthText

/** 이번에 자란 길이와 다음 생물까지 남은 길이. */
@Composable
internal fun GrownLengthView(previous: SeaCreatureGrowth, growth: SeaCreatureGrowth, modifier: Modifier = Modifier) {
    val grown = lengthText(growth.lengthMillimeters - previous.lengthMillimeters)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = if (growth.creature == previous.creature) "이번에 $grown 자랐습니다" else "$grown 자라 새로운 생물을 만났습니다",
            style = MaterialTheme.typography.titleMedium,
        )
        SeaCreatureStatus(growth = growth)
    }
}

@Preview
@Composable
private fun GrownLengthViewPreview() {
    JellyTubeTheme { GrownLengthView(previous = SeaCreatureGrowth(73), growth = SeaCreatureGrowth(85)) }
}
