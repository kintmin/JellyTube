package com.kintmin.presentation.ui.fullscreen.lyrics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayContentSecondary
import com.kintmin.presentation.theme.overlayScrim
import com.kintmin.presentation.ui.fullscreen.FullscreenLyricLineUiState
import kotlin.math.abs

private val LINE_HEIGHT = 32.dp
private val TRANSLATION_HEIGHT = 24.dp
private val ACTIVE_FONT_SIZE = 18.sp
// 지금 줄은 넘치면 이만큼까지 글자를 줄여 맞추고, 그래도 넘치면 자른다.
private val ACTIVE_MIN_FONT_SIZE = 12.6.sp
private val CONTEXT_FONT_SIZE = 15.sp
private val TRANSLATION_FONT_SIZE = 13.sp

private val textShadow = Shadow(color = overlayScrim, blurRadius = 6f)

/**
 * 지금 줄을 가운데에 두고 위아래로 [lineCount] 만큼 보인다. 줄 하나는 늘 한 줄이라 높이가 바뀌지 않는다.
 * 곡에 번역이 하나라도 있으면 지금 줄 아래에 번역 칸을 늘 남긴다 — 줄마다 생겼다 사라지면 위아래가 튄다.
 */
@Composable
fun FullscreenLyricsView(
    lines: List<FullscreenLyricLineUiState>,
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
                            style = TextStyle(color = overlayContentSecondary, fontSize = TRANSLATION_FONT_SIZE, shadow = textShadow),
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
            style = TextStyle(color = overlayContent, fontWeight = FontWeight.Bold, shadow = textShadow),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = ACTIVE_MIN_FONT_SIZE, maxFontSize = ACTIVE_FONT_SIZE),
        )
    } else {
        BasicText(
            text = text,
            style = TextStyle(
                color = overlayContent.copy(alpha = if (distance == 1) 0.6f else 0.35f),
                fontSize = CONTEXT_FONT_SIZE,
                shadow = textShadow,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun FullscreenLyricsViewPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            FullscreenLyricsView(
                lines = listOf(
                    FullscreenLyricLineUiState("창밖에 비가 내리면", null),
                    FullscreenLyricLineUiState("너의 목소리가 들려 오래된 노래처럼 조용히 길게 이어지는 한 줄", "I hear your voice"),
                    FullscreenLyricLineUiState("젖은 길 위로 걸어가", null),
                ),
                activeIndex = 1,
                lineCount = 3,
            )
        }
    }
}
