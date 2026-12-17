package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 시간은 롤 위에 떠 있는 [KaraokePitchTimeLabel] 이 보인다. 여기 두면 한 줄을 더 차지한다. */
@Composable
fun KaraokePitchControlsView(
    modifier: Modifier,
    isPlaying: Boolean,
    guideVolume: Float,
    originalVolume: Float,
    onClickPlayPause: () -> Unit,
    onChangeGuideVolume: (Float) -> Unit,
    onChangeOriginalVolume: (Float) -> Unit,
) {
    // 소리 아이콘 버튼의 안쪽 여백이 왼쪽 여백을 대신한다
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        // 슬라이더를 끝까지 올리는 손가락이 재생 버튼에 닿지 않게 띄운다
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            KaraokePitchVolumeRow("원곡", originalVolume, onChangeOriginalVolume, rememberMuteToggle(originalVolume, onChangeOriginalVolume))
            KaraokePitchVolumeRow("가이드음", guideVolume, onChangeGuideVolume, rememberMuteToggle(guideVolume, onChangeGuideVolume))
        }
        KaraokePitchPlayPauseButton(isPlaying = isPlaying, onClick = onClickPlayPause)
    }
}

/** 낮은 창의 한 줄 조작부. 소리 끄기와 재생만 바로 두고, 슬라이더는 볼륨 버튼의 창에 넣는다. */
@Composable
fun KaraokePitchCompactControlsView(
    modifier: Modifier,
    isPlaying: Boolean,
    guideVolume: Float,
    originalVolume: Float,
    onClickPlayPause: () -> Unit,
    onChangeGuideVolume: (Float) -> Unit,
    onChangeOriginalVolume: (Float) -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MuteTextButton(label = "원곡", volume = originalVolume, onClick = rememberMuteToggle(originalVolume, onChangeOriginalVolume))
        MuteTextButton(label = "가이드음", volume = guideVolume, onClick = rememberMuteToggle(guideVolume, onChangeGuideVolume))
        KaraokePitchVolumeMenuButton(
            guideVolume = guideVolume,
            originalVolume = originalVolume,
            onChangeGuideVolume = onChangeGuideVolume,
            onChangeOriginalVolume = onChangeOriginalVolume,
        )
        Spacer(Modifier.width(8.dp))
        KaraokePitchPlayPauseButton(isPlaying = isPlaying, onClick = onClickPlayPause)
    }
}

@Composable
private fun MuteTextButton(label: String, volume: Float, onClick: () -> Unit) {
    val isMuted = volume == 0f
    TextButton(
        modifier = Modifier.semantics { contentDescription = if (isMuted) "$label 소리 켜기" else "$label 소리 끄기" },
        onClick = onClick,
        colors = JellyTubeButtonColors.text(),
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = JellyTubeTheme.colors.contentMuted,
        )
        Spacer(Modifier.width(4.dp))
        Text(text = label, color = JellyTubeTheme.colors.contentMuted)
    }
}

@Preview
@Composable
private fun KaraokePitchCompactControlsViewPreview() {
    JellyTubeTheme {
        KaraokePitchCompactControlsView(
            modifier = Modifier,
            isPlaying = false,
            guideVolume = 0f,
            originalVolume = 1f,
            onClickPlayPause = {},
            onChangeGuideVolume = {},
            onChangeOriginalVolume = {},
        )
    }
}

@Preview
@Composable
private fun KaraokePitchControlsViewPreview() {
    JellyTubeTheme {
        KaraokePitchControlsView(
            modifier = Modifier,
            isPlaying = true,
            guideVolume = 0.5f,
            originalVolume = 1f,
            onClickPlayPause = {},
            onChangeGuideVolume = {},
            onChangeOriginalVolume = {},
        )
    }
}
