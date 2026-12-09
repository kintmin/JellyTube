package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeButtonColors
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.common.JellyTubeDropdownMenu

/** 낮은 창에서 조작부를 세우는 오른쪽 기둥의 폭. 음표 편집의 고른 음표 줄(이름, ▲▼, 지우기)이 한 줄에 드는 폭이다. */
val KaraokePitchSidePanelWidth = 380.dp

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
            VolumeRow("원곡", originalVolume, onChangeOriginalVolume, rememberMuteToggle(originalVolume, onChangeOriginalVolume))
            VolumeRow("가이드음", guideVolume, onChangeGuideVolume, rememberMuteToggle(guideVolume, onChangeGuideVolume))
        }
        PlayPauseButton(isPlaying = isPlaying, onClick = onClickPlayPause)
    }
}

/**
 * 낮은 창의 한 줄 조작부. 소리 끄기와 재생만 바로 두고, 슬라이더는 볼륨 버튼의 창에 넣는다 —
 * 곡을 듣는 동안 자주 바꾸는 값이 아니라 음표 화면 높이를 내줄 만하지 않다.
 */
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
    val toggleOriginal = rememberMuteToggle(originalVolume, onChangeOriginalVolume)
    val toggleGuide = rememberMuteToggle(guideVolume, onChangeGuideVolume)
    var isShowVolume by remember { mutableStateOf(false) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MuteTextButton(label = "원곡", volume = originalVolume, onClick = toggleOriginal)
        MuteTextButton(label = "가이드음", volume = guideVolume, onClick = toggleGuide)
        Box {
            IconButton(onClick = { isShowVolume = true }) {
                Icon(imageVector = Icons.Rounded.Tune, contentDescription = "볼륨 조절", tint = contentMuted)
            }
            JellyTubeDropdownMenu(
                expanded = isShowVolume,
                onDismissRequest = { isShowVolume = false },
            ) {
                Column(modifier = Modifier.width(300.dp).padding(end = 16.dp)) {
                    VolumeRow("원곡", originalVolume, onChangeOriginalVolume, toggleOriginal)
                    VolumeRow("가이드음", guideVolume, onChangeGuideVolume, toggleGuide)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        PlayPauseButton(isPlaying = isPlaying, onClick = onClickPlayPause)
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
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
private fun rememberMuteToggle(volume: Float, onChange: (Float) -> Unit): () -> Unit {
    // 슬라이더로 0 까지 내린 뒤 켜도 그 직전 크기로 돌아오게, 0 이 아니었던 마지막 값을 쥔다
    var lastAudible by remember { mutableFloatStateOf(volume.takeIf { it > 0f } ?: 1f) }
    SideEffect { if (volume > 0f) lastAudible = volume }
    val currentVolume by rememberUpdatedState(volume)
    val currentOnChange by rememberUpdatedState(onChange)
    return remember { { currentOnChange(if (currentVolume == 0f) lastAudible else 0f) } }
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
            tint = contentMuted,
        )
        Spacer(Modifier.width(4.dp))
        Text(text = label, color = contentMuted)
    }
}

@Composable
private fun VolumeRow(label: String, volume: Float, onChange: (Float) -> Unit, onToggleMute: () -> Unit) {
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
                tint = contentMuted,
            )
        }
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
