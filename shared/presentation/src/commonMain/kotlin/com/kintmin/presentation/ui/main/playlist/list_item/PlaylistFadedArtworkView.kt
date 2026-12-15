package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.animation.NowPlayingBars
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.artworkAccentFallback
import com.kintmin.presentation.theme.fadeMaskOpaque
import com.kintmin.presentation.theme.overlayScrimStrong
import com.kintmin.presentation.component.artwork.AudioArtwork
import kotlin.math.pow

private const val FADE_START = 0.55f
private const val FADE_STOP_COUNT = 16

// 클수록 앞에서 빨리 옅어지고 꼬리가 짧다. 2 는 가파르고, 1 은 글자 앞까지 꼬리가 남는다.
private const val FADE_POWER = 1.5f

// 선형 구간을 이으면 기울기가 꺾이는 자리마다 세로 줄이 보인다. 시작과 끝의 기울기가 0 인 smoothstep 을 촘촘히 찍는다.
// 그 값을 거듭제곱한다. 어두운 배경 위에서는 10~30% 만 남은 밝은 그림도 또렷해 끝이 글자 앞까지 붙어 보인다.
private val FADE_MASK = Brush.horizontalGradient(
    *Array(FADE_STOP_COUNT + 1) { i ->
        val t = i.toFloat() / FADE_STOP_COUNT
        val remaining = 1f - t * t * (3f - 2f * t)
        (FADE_START + (1f - FADE_START) * t) to fadeMaskOpaque.copy(alpha = remaining.pow(FADE_POWER))
    },
)

/** 리스트 보기의 플레이리스트 표지. 틀 없이 행 높이를 채우고 오른쪽으로 갈수록 배경에 녹아든다. */
@Composable
fun PlaylistFadedArtworkView(
    modifier: Modifier,
    imageFileFullPath: String?,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
) {
    Box(modifier = modifier) {
        AudioArtwork(
            imageFileFullPath = imageFileFullPath,
            modifier = Modifier
                .matchParentSize()
                // 배경색으로 덮지 않고 그림의 알파를 깎는다. 어느 화면 배경과 눌림 ink 위에서도 같은 모양으로 녹아든다.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = FADE_MASK, blendMode = BlendMode.DstIn)
                }
                .background(MaterialTheme.colorScheme.surface),
        ) {
            if (!isNowPlaying) return@AudioArtwork
            // 곡 목록처럼 그림 전체를 어둡게 덮는다. 그림과 같이 녹아들도록 마스크 안에 둔다.
            // 막대 색이 대비를 맞춘 기준 면이 이 scrim 이다.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(overlayScrimStrong),
            )
        }
        if (isNowPlaying) {
            // 막대는 마스크 밖에 둔다. 안에 두면 오른쪽 절반이 그림과 함께 옅어진다.
            NowPlayingBars(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
                    // 기둥은 Canvas 라 스크린리더에 아무것도 남기지 않는다.
                    .semantics { contentDescription = if (isPlaying) "재생 중" else "일시정지" },
                isPlaying = isPlaying,
                color = accentColor,
            )
        }
    }
}

@Preview
@Composable
fun PlaylistFadedArtworkPreview() {
    JellyTubeTheme {
        PlaylistFadedArtworkView(
            modifier = Modifier.width(96.dp).height(72.dp),
            imageFileFullPath = null,
            isNowPlaying = true,
            isPlaying = true,
            accentColor = artworkAccentFallback,
        )
    }
}
