package com.kintmin.presentation.ui.listening_mode.clock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayScrim
import kotlin.time.Clock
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

/** 글자는 판의 너비에 맞춰 커진다. 크기를 바꾸는 것은 너비를 바꾸는 것이다. */
@Composable
fun ListeningModeClockView(modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(nowClockText()) }
    LaunchedEffect(Unit) {
        while (true) {
            // 분이 바뀌는 순간에 맞춰 깬다. 그 사이에는 다시 그릴 것이 없다.
            delay(MILLIS_PER_MINUTE - Clock.System.now().toEpochMilliseconds() % MILLIS_PER_MINUTE)
            text = nowClockText()
        }
    }
    BasicText(
        text = text,
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        style = TextStyle(
            color = overlayContent,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            shadow = Shadow(overlayScrim, blurRadius = 12f),
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 200.sp),
    )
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
