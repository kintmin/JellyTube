package com.kintmin.presentation.ui.fullscreen.playback_bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayContentSecondary
import com.kintmin.presentation.ui.player_detail.control.PlaybackSliderView
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 일시정지, 지금 시각, 재생바, 길이. 구간 반복은 이 화면에서 다루지 않는다. */
@Composable
fun FullscreenPlaybackBarView(
    isPlaying: Boolean,
    position: Duration,
    duration: Duration,
    onClickPlayOrPause: () -> Unit,
    onChangeSeek: (Float) -> Unit,
    onFinishSeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalSeconds = max(1L, duration.inWholeSeconds)
    val positionSeconds = min(position.inWholeMilliseconds / 1000f, totalSeconds.toFloat())
    Row(
        modifier = modifier.padding(start = 4.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClickPlayOrPause) {
            Icon(
                modifier = Modifier.size(24.dp),
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "일시정지" else "재생",
                tint = overlayContent,
            )
        }
        Text(
            text = position.inWholeSeconds.coerceAtMost(totalSeconds).seconds.to_hh_colon_mm_colon_ss(),
            color = overlayContentSecondary,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            PlaybackSliderView(
                playbackSeconds = totalSeconds,
                currentPositionSeconds = positionSeconds,
                isPlaying = isPlaying,
                repeatRangeStartSeconds = null,
                repeatRangeEndSeconds = null,
                onValueChange = onChangeSeek,
                onValueChangeFinished = onFinishSeek,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = totalSeconds.seconds.to_hh_colon_mm_colon_ss(),
            color = overlayContentSecondary,
            fontSize = 12.sp,
        )
    }
}

@Preview
@Composable
private fun FullscreenPlaybackBarViewPreview() {
    JellyTubeTheme {
        FullscreenPlaybackBarView(
            isPlaying = true,
            position = 72.seconds,
            duration = 228.seconds,
            onClickPlayOrPause = {},
            onChangeSeek = {},
            onFinishSeek = {},
        )
    }
}
