package com.kintmin.presentation.ui.listening_mode.sized_text

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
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

/** 판 없이 표지 위에 바로 얹는 한 줄. 글자는 너비에 맞춰 커진다 — 크기를 바꾸는 것은 너비를 바꾸는 것이다. */
@Composable
fun ListeningModeSizedTextView(text: String, modifier: Modifier = Modifier) {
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
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 200.sp),
    )
}

@Preview
@Composable
private fun ListeningModeSizedTextViewPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.width(200.dp)) {
            ListeningModeSizedTextView(text = "비 오는 밤")
        }
    }
}
