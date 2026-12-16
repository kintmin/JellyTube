package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.JellyTubeDropdownMenu
import com.kintmin.presentation.designsystem.component.JellyTubeSliderDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 낮은 창에서 슬라이더를 버튼 뒤의 창에 넣는다. 자주 바꾸는 값이 아니라 음표 화면 높이를 내줄 만하지 않다. */
@Composable
fun KaraokePitchVolumeMenuButton(
    guideVolume: Float,
    originalVolume: Float,
    onChangeGuideVolume: (Float) -> Unit,
    onChangeOriginalVolume: (Float) -> Unit,
) {
    // 창이 닫혀 있는 동안에도 끄기 전 크기를 쥐고 있어야 해서 여기서 만든다
    val toggleOriginal = rememberMuteToggle(originalVolume, onChangeOriginalVolume)
    val toggleGuide = rememberMuteToggle(guideVolume, onChangeGuideVolume)
    var isShowVolume by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isShowVolume = true }) {
            Icon(imageVector = Icons.Rounded.Tune, contentDescription = "볼륨 조절", tint = JellyTubeTheme.colors.contentMuted)
        }
        JellyTubeDropdownMenu(
            expanded = isShowVolume,
            onDismissRequest = { isShowVolume = false },
        ) {
            Column(modifier = Modifier.width(300.dp).padding(end = 16.dp)) {
                KaraokePitchVolumeRow("원곡", originalVolume, onChangeOriginalVolume, toggleOriginal)
                KaraokePitchVolumeRow("가이드음", guideVolume, onChangeGuideVolume, toggleGuide)
            }
        }
    }
}

@Composable
fun KaraokePitchPlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    FilledIconButton(
        modifier = Modifier.size(56.dp),
        onClick = onClick,
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "일시정지" else "재생",
        )
    }
}

/** 누를 때마다 소리를 끄거나, 끄기 전 크기로 되돌린다. */
@Composable
internal fun rememberMuteToggle(volume: Float, onChange: (Float) -> Unit): () -> Unit {
    // 슬라이더로 0 까지 내린 뒤 켜도 그 직전 크기로 돌아오게, 0 이 아니었던 마지막 값을 쥔다
    var lastAudible by remember { mutableFloatStateOf(volume.takeIf { it > 0f } ?: 1f) }
    SideEffect { if (volume > 0f) lastAudible = volume }
    val currentVolume by rememberUpdatedState(volume)
    val currentOnChange by rememberUpdatedState(onChange)
    return remember { { currentOnChange(if (currentVolume == 0f) lastAudible else 0f) } }
}

@Composable
internal fun KaraokePitchVolumeRow(label: String, volume: Float, onChange: (Float) -> Unit, onToggleMute: () -> Unit) {
    val isMuted = volume == 0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onToggleMute) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isMuted) "$label 소리 켜기" else "$label 소리 끄기",
                tint = JellyTubeTheme.colors.contentMuted,
            )
        }
        // 두 줄의 슬라이더 시작을 맞추려고 라벨 폭을 고정한다.
        Text(
            modifier = Modifier.width(56.dp),
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = JellyTubeTheme.colors.contentMuted,
        )
        Slider(
            colors = JellyTubeSliderDefaults.colors(),
            modifier = Modifier.weight(1f),
            value = volume,
            onValueChange = onChange,
        )
    }
}

@Preview
@Composable
private fun KaraokePitchVolumeMenuButtonPreview() {
    JellyTubeTheme {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KaraokePitchVolumeMenuButton(
                guideVolume = 0.5f,
                originalVolume = 1f,
                onChangeGuideVolume = {},
                onChangeOriginalVolume = {},
            )
            KaraokePitchPlayPauseButton(isPlaying = false, onClick = {})
        }
    }
}

@Preview
@Composable
private fun KaraokePitchVolumeRowPreview() {
    JellyTubeTheme {
        KaraokePitchVolumeRow("가이드음", 0.5f, {}, {})
    }
}
