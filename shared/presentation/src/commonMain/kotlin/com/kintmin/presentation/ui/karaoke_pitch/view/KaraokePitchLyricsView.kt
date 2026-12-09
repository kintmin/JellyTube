package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.usecase.activeLyricIndex
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted

/**
 * 지금 줄과 다음 줄만 제자리에 둔다. 가사가 흐르면 음표를 보며 읽기 어렵다.
 * 가사에는 줄 단위 시각만 있어 음절을 음표에 붙이지 않는다.
 */
@Composable
fun KaraokePitchLyricsView(
    modifier: Modifier,
    lyrics: List<LyricsLine>,
    hasLyricsFile: Boolean,
    positionMs: Long,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (lyrics.isEmpty()) {
            Text(
                text = if (hasLyricsFile) "시각이 없는 가사라 음정과 함께 흐르지 않습니다" else "가사가 없습니다",
                style = MaterialTheme.typography.bodyMedium,
                color = contentMuted,
            )
            return@Column
        }
        val active = activeLyricIndex(lyrics, positionMs)
        Text(
            text = lyrics.getOrNull(active)?.text.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = lyrics.getOrNull(active + 1)?.text.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun KaraokePitchLyricsViewPreview() {
    JellyTubeTheme {
        KaraokePitchLyricsView(
            modifier = Modifier,
            lyrics = listOf(
                LyricsLine(timeMs = 900, text = "하늘 끝에서 흘린 눈물이"),
                LyricsLine(timeMs = 5_400, text = "바람이 되어 너에게 닿기를"),
            ),
            hasLyricsFile = true,
            positionMs = 2_000,
        )
    }
}
