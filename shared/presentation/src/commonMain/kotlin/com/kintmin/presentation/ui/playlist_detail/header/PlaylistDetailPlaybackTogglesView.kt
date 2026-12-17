package com.kintmin.presentation.ui.playlist_detail.header

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.component.PlaybackToggleButton
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 셔플과 반복. 부르는 자리의 Row 에 두 버튼을 그대로 놓는다. */
@Composable
fun PlaylistDetailPlaybackTogglesView(
    isShuffling: Boolean,
    isRepeating: Boolean,
    sendIntent: (PlaylistDetailHeaderIntent) -> Unit,
) {
        PlaybackToggleButton(
            imageVector = Icons.Rounded.Shuffle,
            label = "셔플",
            isOn = isShuffling,
            onClick = {
                sendIntent(PlaylistDetailHeaderIntent.OnClickShuffle)
            },
        )
        PlaybackToggleButton(
            imageVector = Icons.Rounded.Repeat,
            label = "반복",
            isOn = isRepeating,
            onClick = {
                sendIntent(PlaylistDetailHeaderIntent.OnClickRepeat)
            },
        )
}

@Preview
@Composable
fun PlaylistDetailPlaybackTogglesPreview() {
    JellyTubeTheme {
        Row {
            PlaylistDetailPlaybackTogglesView(isShuffling = true, isRepeating = false, sendIntent = {})
        }
    }
}
