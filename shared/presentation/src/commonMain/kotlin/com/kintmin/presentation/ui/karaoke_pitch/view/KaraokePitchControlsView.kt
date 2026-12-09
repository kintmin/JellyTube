package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun KaraokePitchControlsView(
    modifier: Modifier,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    guideVolume: Float,
    originalVolume: Float,
    onClickPlayPause: () -> Unit,
    onChangeGuideVolume: (Float) -> Unit,
    onChangeOriginalVolume: (Float) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledIconButton(
                modifier = Modifier.size(56.dp),
                onClick = onClickPlayPause,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "일시정지" else "재생",
                )
            }
            Text(
                text = "${positionMs.milliseconds.to_hh_colon_mm_colon_ss()} / ${durationMs.milliseconds.to_hh_colon_mm_colon_ss()}",
                style = MaterialTheme.typography.labelLarge,
                color = contentMuted,
            )
        }
        VolumeRow(label = "원곡", volume = originalVolume, onChange = onChangeOriginalVolume)
        VolumeRow(label = "가이드음", volume = guideVolume, onChange = onChangeGuideVolume)
    }
}

@Composable
private fun VolumeRow(label: String, volume: Float, onChange: (Float) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = if (volume > 0f) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = null,
            tint = contentMuted,
        )
        // 두 줄의 슬라이더 시작을 맞추려고 라벨 폭을 고정한다.
        Text(
            modifier = Modifier.width(56.dp),
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentMuted,
        )
        Slider(
            modifier = Modifier.weight(1f),
            value = volume,
            onValueChange = onChange,
        )
    }
}

@Preview
@Composable
private fun KaraokePitchControlsViewPreview() {
    JellyTubeTheme {
        KaraokePitchControlsView(
            modifier = Modifier,
            positionMs = 83_000,
            durationMs = 240_000,
            isPlaying = true,
            guideVolume = 0.5f,
            originalVolume = 1f,
            onClickPlayPause = {},
            onChangeGuideVolume = {},
            onChangeOriginalVolume = {},
        )
    }
}
