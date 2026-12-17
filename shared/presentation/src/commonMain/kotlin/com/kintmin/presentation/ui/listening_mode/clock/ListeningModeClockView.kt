package com.kintmin.presentation.ui.listening_mode.clock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.listening_mode.sized_text.ListeningModeSizedTextView
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private const val MILLIS_PER_MINUTE = 60_000L

internal fun clockText(hour: Int, minute: Int): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

private fun nowClockText(): String {
    val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    return clockText(now.hour, now.minute)
}

@Composable
fun ListeningModeClockView(modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(nowClockText()) }
    LaunchedEffect(Unit) {
        while (true) {
            // 분이 바뀌는 순간에 맞춰 깬다. 그 사이에는 다시 그릴 것이 없다.
            delay((MILLIS_PER_MINUTE - Clock.System.now().toEpochMilliseconds() % MILLIS_PER_MINUTE).milliseconds)
            text = nowClockText()
        }
    }
    ListeningModeSizedTextView(text = text, modifier = modifier)
}

@Preview
@Composable
private fun ListeningModeClockViewPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.width(200.dp)) {
            ListeningModeClockView()
        }
    }
}
