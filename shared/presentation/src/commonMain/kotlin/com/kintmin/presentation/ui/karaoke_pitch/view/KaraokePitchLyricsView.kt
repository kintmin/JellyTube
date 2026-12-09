package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.usecase.activeLyricIndex
import com.kintmin.presentation.animation.rememberLyricLineTransition
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import kotlin.math.roundToInt

private val LINE_GAP = 6.dp

/**
 * 지금 줄과 다음 줄만 제자리에 둔다. 가사가 흐르면 음표를 보며 읽기 어렵다.
 * 가사에는 줄 단위 시각만 있어 음절을 음표에 붙이지 않는다.
 *
 * 다음 줄로 넘어갈 때는 지금 줄이 위로 빠지고 다음 줄이 그 자리로 올라오며 커지고 진해진다.
 */
@Composable
fun KaraokePitchLyricsView(
    modifier: Modifier,
    lyrics: List<LyricsLine>,
    hasLyricsFile: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            // 아래 슬라이더는 터치 영역이 막대보다 커서 막대 위에 보이지 않는 여백이 있다. 아래를 비워 위아래를 맞춘다.
            .padding(start = 20.dp, end = 20.dp, top = 16.dp),
    ) {
        if (lyrics.isEmpty()) {
            Text(
                text = if (hasLyricsFile) "시각이 없는 가사라 음정과 함께 흐르지 않습니다" else "가사가 없습니다",
                style = MaterialTheme.typography.bodyMedium,
                color = contentMuted,
            )
            return@Column
        }
        val transition = rememberLyricLineTransition(activeLyricIndex(lyrics, positionMs), isPlaying)
        val index = transition.index
        val progress = transition.progress
        // 두 줄 사이를 보간하므로 색을 비워 두지 않는다. 비우면 보간이 투명에서 시작한다.
        val currentStyle = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val nextStyle = MaterialTheme.typography.bodyMedium.copy(color = contentMuted)

        LyricsWindow(
            modifier = Modifier.fillMaxWidth(),
            progress = progress,
        ) {
            LyricText(lyrics.getOrNull(index - 1), lerp(nextStyle, currentStyle, 1f - progress), 1f - progress, maxLines = 2)
            LyricText(lyrics.getOrNull(index), lerp(nextStyle, currentStyle, progress), 1f, maxLines = 2)
            LyricText(lyrics.getOrNull(index + 1), nextStyle, progress, maxLines = 1)
        }
    }
}

/**
 * 이전 줄, 지금 줄, 다음 줄을 세로로 잇고, 넘어오기 [progress] 만큼 이전 줄 높이를 위로 밀어 올린다.
 * 0 이면 이전 줄이 맨 위에 있고, 1 이면 지금 줄이 맨 위에 있다. 창 밖은 잘라 낸다.
 * 창 높이는 보이는 두 줄에 맞춘다 — 비워 둔 줄 없이 아래 조작부에 붙는다. 넘어가는 동안에는 앞뒤
 * 높이 사이를 함께 옮겨, 지금 줄이 접히는 가사에서도 높이가 한 번에 튀지 않는다.
 */
@Composable
private fun LyricsWindow(
    modifier: Modifier,
    progress: Float,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier.clipToBounds()) { measurables, constraints ->
        val gap = LINE_GAP.roundToPx()
        val placeables = measurables.map {
            it.measure(Constraints(maxWidth = constraints.maxWidth))
        }
        val (previous, current, next) = placeables.map { it.height }
        val height = (previous + gap + current) * (1f - progress) + (current + gap + next) * progress
        layout(constraints.maxWidth, height.roundToInt()) {
            var y = -((placeables[0].height + gap) * progress).roundToInt()
            placeables.forEach {
                it.place(0, y)
                y += it.height + gap
            }
        }
    }
}

@Composable
private fun LyricText(line: LyricsLine?, style: TextStyle, alpha: Float, maxLines: Int) {
    Text(
        modifier = Modifier.alpha(alpha),
        text = line?.text.orEmpty(),
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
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
            isPlaying = false,
        )
    }
}
