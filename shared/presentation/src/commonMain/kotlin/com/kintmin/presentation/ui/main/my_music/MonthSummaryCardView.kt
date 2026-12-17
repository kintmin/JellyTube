package com.kintmin.presentation.ui.main.my_music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.SummaryStat
import com.kintmin.presentation.designsystem.theme.CardShape
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
internal fun MonthSummaryCard(
    listenedText: String,
    audioMediaCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SummaryStat(modifier = Modifier.weight(1f), label = "이번 달 감상 시간", value = listenedText, isAccent = true)
        SummaryStat(modifier = Modifier.weight(1f), label = "이번 달 들은 곡", value = "${audioMediaCount}곡", isAccent = false)
    }
}

@Preview
@Composable
private fun MonthSummaryCardPreview() {
    JellyTubeTheme {
        MonthSummaryCard(listenedText = "12시간 34분", audioMediaCount = 87)
    }
}
