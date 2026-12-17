package com.kintmin.presentation.ui.audio_media_detail.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.SummaryStat
import com.kintmin.presentation.designsystem.theme.CardShape
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin

@Composable
fun AudioMediaListeningView(
    playCount: Int,
    listenedText: String,
    modifier: Modifier = Modifier,
) {
    // 0회·0분 카드는 숫자처럼 보이지만 알려 주는 것이 없다.
    if (playCount == 0) {
        Text(
            modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            text = "아직 들은 기록이 없습니다.",
            style = MaterialTheme.typography.bodyLarge,
            color = JellyTubeTheme.colors.contentMuted,
        )
        return
    }
    Row(
        modifier = modifier
            .padding(horizontal = screenHorizontalMargin)
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SummaryStat(modifier = Modifier.weight(1f), label = "재생 횟수", value = "${playCount}회", isAccent = false)
        SummaryStat(modifier = Modifier.weight(1f), label = "감상 시간", value = listenedText, isAccent = true)
    }
}

@Preview
@Composable
private fun AudioMediaListeningViewPreview() {
    JellyTubeTheme {
        AudioMediaListeningView(playCount = 12, listenedText = "43분")
    }
}

@Preview
@Composable
private fun AudioMediaListeningViewEmptyPreview() {
    JellyTubeTheme {
        AudioMediaListeningView(playCount = 0, listenedText = "0분")
    }
}
