package com.kintmin.presentation.ui.main.my_music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.accentContent

@Composable
internal fun MonthSummaryCard(
    listenedText: String,
    audioMediaCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SummaryStat(modifier = Modifier.weight(1f), label = "이번 달 감상 시간", value = listenedText, isAccent = true)
        SummaryStat(modifier = Modifier.weight(1f), label = "이번 달 들은 곡", value = "${audioMediaCount}곡", isAccent = false)
    }
}

@Composable
internal fun SummaryStat(label: String, value: String, isAccent: Boolean, modifier: Modifier = Modifier) {
    // 라벨과 값을 한 덩어리로 읽게 한다.
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = if (isAccent) accentContent else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Preview
@Composable
private fun MonthSummaryCardPreview() {
    JellyTubeTheme {
        MonthSummaryCard(listenedText = "12시간 34분", audioMediaCount = 87)
    }
}
