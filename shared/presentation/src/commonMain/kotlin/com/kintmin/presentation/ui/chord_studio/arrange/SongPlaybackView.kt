package com.kintmin.presentation.ui.chord_studio.arrange

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.PlaybackSliderView
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchPlayPauseButton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/** 펼친 곡은 몇 분이 되기도 해서, 멈춘 자리에서 잇고 끌어서 넘겨 듣게 한다. */
@Composable
internal fun SongPlaybackView(
    isPlaying: Boolean,
    position: State<Duration>,
    length: Duration,
    onClickPlayPause: () -> Unit,
    onSeek: (Duration) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KaraokePitchPlayPauseButton(isPlaying = isPlaying, onClick = onClickPlayPause)
        Column(modifier = Modifier.weight(1f)) {
            PlaybackSliderView(
                playbackSeconds = length.inWholeSeconds,
                currentPositionSeconds = position.value.toDouble(DurationUnit.SECONDS).toFloat().coerceAtMost(length.inWholeSeconds.toFloat()),
                isPlaying = isPlaying,
                repeatRangeStartSeconds = null,
                repeatRangeEndSeconds = null,
                onValueChange = { onSeek(it.toDouble().seconds) },
                onValueChangeFinished = onSeekFinished,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(position.value, length).forEach {
                    Text(
                        text = it.to_hh_colon_mm_colon_ss(),
                        style = MaterialTheme.typography.bodySmall,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SongPlaybackViewPreview() {
    JellyTubeTheme {
        SongPlaybackView(
            isPlaying = true,
            position = remember { mutableStateOf(42.seconds) },
            length = 114.seconds,
            onClickPlayPause = {},
            onSeek = {},
            onSeekFinished = {},
        )
    }
}
