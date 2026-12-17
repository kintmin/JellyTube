package com.kintmin.presentation.ui.listening_mode.lyrics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.LyricsActiveLineStyle
import com.kintmin.presentation.ui.listening_mode.FAR_LINE_ALPHA
import com.kintmin.presentation.ui.listening_mode.ListeningModeLyricLineUiState
import com.kintmin.presentation.ui.listening_mode.NEAR_LINE_ALPHA
import kotlin.math.abs

private val LINE_HEIGHT = 32.dp
private val TRANSLATION_HEIGHT = 24.dp
// 지금 줄은 넘치면 이 비율까지 글자를 줄여 맞추고, 그래도 넘치면 자른다.
private const val ACTIVE_MIN_FONT_SCALE = 0.7f

private val textShadow: Shadow
    @Composable @ReadOnlyComposable get() = Shadow(color = JellyTubeTheme.colors.overlayScrim, blurRadius = 6f)

/** 곡에 번역이 하나라도 있으면 번역 칸을 늘 남긴다 — 줄마다 생겼다 사라지면 위아래가 튄다. */
@Composable
fun ListeningModeLyricsView(
    lines: List<ListeningModeLyricLineUiState>,
    activeIndex: Int,
    lineCount: Int,
    modifier: Modifier = Modifier,
) {
    val half = lineCount / 2
    val hasTranslation = lines.any { it.translation != null }
    Column(modifier = modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        for (offset in -half..half) {
            val line = lines.getOrNull(activeIndex + offset)
            Box(
                modifier = Modifier.fillMaxWidth().height(LINE_HEIGHT),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (line != null) LyricLineText(text = line.text, distance = abs(offset))
            }
            if (offset == 0 && hasTranslation) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(TRANSLATION_HEIGHT),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    line?.translation?.let {
                        BasicText(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium.copy(color = JellyTubeTheme.colors.overlayContentSecondary, shadow = textShadow),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricLineText(text: String, distance: Int) {
    if (distance == 0) {
        BasicText(
            text = text,
            style = LyricsActiveLineStyle.copy(color = JellyTubeTheme.colors.overlayContent, shadow = textShadow),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = LyricsActiveLineStyle.fontSize * ACTIVE_MIN_FONT_SCALE,
                maxFontSize = LyricsActiveLineStyle.fontSize,
            ),
        )
    } else {
        BasicText(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = JellyTubeTheme.colors.overlayContent.copy(alpha = if (distance == 1) NEAR_LINE_ALPHA else FAR_LINE_ALPHA),
                shadow = textShadow,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun ListeningModeLyricsViewPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            ListeningModeLyricsView(
                lines = listOf(
                    ListeningModeLyricLineUiState("창밖에 비가 내리면", null),
                    ListeningModeLyricLineUiState("너의 목소리가 들려 오래된 노래처럼 조용히 길게 이어지는 한 줄", "I hear your voice"),
                    ListeningModeLyricLineUiState("젖은 길 위로 걸어가", null),
                ),
                activeIndex = 1,
                lineCount = 3,
            )
        }
    }
}
