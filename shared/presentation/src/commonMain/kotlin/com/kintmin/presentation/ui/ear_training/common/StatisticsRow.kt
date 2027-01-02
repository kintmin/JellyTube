package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.card.CardRowGroup
import com.kintmin.presentation.component.core.card.CardValueRow

/** 통계로 들어가는 한 줄. */
@Composable
internal fun StatisticsRow(onClick: () -> Unit) =
    CardValueRow(icon = Icons.Rounded.BarChart, title = "통계", value = "무엇을 무엇으로 들었나", onClick = onClick)

@Preview
@Composable
private fun StatisticsRowPreview() {
    JellyTubeTheme { CardRowGroup { StatisticsRow(onClick = {}) } }
}
