package com.kintmin.presentation.ui.audio_edit.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss_dot_sss
import com.kintmin.presentation.ui.audio_edit.AudioEditIntent
import com.kintmin.presentation.ui.audio_edit.AudioEditUiState
import com.kintmin.presentation.ui.audio_edit.waveform.TimelineGrab
import kotlin.time.Duration.Companion.milliseconds

internal const val NO_AUDIO_MESSAGE = "남은 소리가 없어 저장할 수 없습니다. 조각 경계를 꾹 눌러 끌어 되살려주세요."

internal fun AudioEditUiState.gestureHint(grab: TimelineGrab?): String? {
    val grabbedClip = grab?.let { timeline.clips.getOrNull(it.clipIndex) } ?: return null
    return when {
        grab.edge == null -> {
            val groupStartMs = timeline.clips[timeline.groupRangeOf(grab.clipIndex).first].positionMs
            "이동 중 · 시작 ${groupStartMs.milliseconds.to_hh_colon_mm_colon_ss_dot_sss()}"
        }

        grab.edge == AudioEditTimeline.Edge.Start ->
            "길이 조절 중 · 시작 ${grabbedClip.positionMs.milliseconds.to_hh_colon_mm_colon_ss_dot_sss()}"

        else ->
            "길이 조절 중 · 끝 ${grabbedClip.positionEndMs.milliseconds.to_hh_colon_mm_colon_ss_dot_sss()}"
    }
}

/**
 * 자르기 버튼이 할 일. 기준선이 맞닿은 두 조각 사이에 있으면 병합으로 바뀐다.
 *
 * 조각 경계에서는 원래 자를 수 없어(양쪽 최소 길이) 두 동작이 겹치는 위치가 없다.
 */
internal fun AudioEditUiState.splitOrMergeIntent(): AudioEditIntent =
    if (canMerge) AudioEditIntent.OnClickMerge else AudioEditIntent.OnClickSplit

@Composable
fun AudioEditControlsView(
    data: AudioEditUiState,
    grab: TimelineGrab?,
    sendIntent: (AudioEditIntent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        data.waveformLoadingPercent?.let { percent ->
            Text(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
                text = "파형 불러오는 중 $percent%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        val buttonPadding = PaddingValues(horizontal = 8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = screenHorizontalMargin, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding,
                enabled = data.canMerge || data.canSplit,
                onClick = { sendIntent(data.splitOrMergeIntent()) },
            ) {
                Icon(
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                    imageVector = if (data.canMerge) Icons.Rounded.Merge else Icons.Rounded.ContentCut,
                    contentDescription = null,
                )
                Text(
                    modifier = Modifier.padding(start = 4.dp),
                    text = if (data.canMerge) "병합" else "자르기",
                    maxLines = 1,
                )
            }
            OutlinedButton(
                colors = JellyTubeButtonColors.secondary(),
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding,
                enabled = data.canDelete,
                onClick = { sendIntent(AudioEditIntent.OnClickDeleteClip) },
            ) {
                Icon(
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                )
                Text(modifier = Modifier.padding(start = 4.dp), text = "삭제", maxLines = 1)
            }
            OutlinedButton(
                colors = JellyTubeButtonColors.secondary(),
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding,
                onClick = { sendIntent(AudioEditIntent.OnClickTogglePreview) },
            ) {
                Icon(
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                    imageVector = if (data.isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                )
                Text(modifier = Modifier.padding(start = 4.dp), text = if (data.isPreviewPlaying) "멈춤" else "미리듣기", maxLines = 1)
            }
        }

        data.gestureHint(grab)?.let { hint ->
            Text(
                modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 12.dp),
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (!data.timeline.hasAudio) {
            Text(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                text = NO_AUDIO_MESSAGE,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Preview
@Composable
fun AudioEditControlsViewPreview() {
    JellyTubeTheme {
        AudioEditControlsView(
            data = AudioEditUiState.getMock(),
            grab = null,
            sendIntent = {},
        )
    }
}
