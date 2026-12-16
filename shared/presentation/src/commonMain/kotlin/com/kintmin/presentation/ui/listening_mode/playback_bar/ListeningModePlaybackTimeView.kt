package com.kintmin.presentation.ui.listening_mode.playback_bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.listening_mode.sized_text.ListeningModeSizedTextView
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 자릿수가 곡마다 바뀌면 글자 폭이 달라져 자리가 튄다. 시간이 없어도 시를 적는다. */
internal fun playbackTimeText(position: Duration): String =
    position.coerceAtLeast(Duration.ZERO).toComponents { hours, minutes, seconds, _ ->
        listOf(hours, minutes.toLong(), seconds.toLong()).joinToString(":") { it.toString().padStart(2, '0') }
    }

/** 재생바를 글자로 띄울 때. 지금 시간만 적고 옮기지는 못한다. */
@Composable
fun ListeningModePlaybackTimeView(position: Duration, modifier: Modifier = Modifier) {
    ListeningModeSizedTextView(text = playbackTimeText(position), modifier = modifier)
}

@Preview
@Composable
private fun ListeningModePlaybackTimeViewPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.width(200.dp)) {
            ListeningModePlaybackTimeView(position = 63.seconds)
        }
    }
}
