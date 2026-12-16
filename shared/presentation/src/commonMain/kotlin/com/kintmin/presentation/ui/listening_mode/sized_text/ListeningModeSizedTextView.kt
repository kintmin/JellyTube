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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.FillWidthTextMaxFontSize
import com.kintmin.presentation.designsystem.theme.FillWidthTextMinFontSize
import com.kintmin.presentation.designsystem.theme.FillWidthTextStyle
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 판 없이 표지 위에 바로 얹는 한 줄. 글자는 너비에 맞춰 커진다 — 크기를 바꾸는 것은 너비를 바꾸는 것이다. */
@Composable
fun ListeningModeSizedTextView(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        style = FillWidthTextStyle.copy(
            color = JellyTubeTheme.colors.overlayContent,
            shadow = Shadow(JellyTubeTheme.colors.overlayScrim, blurRadius = 12f),
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = FillWidthTextMinFontSize, maxFontSize = FillWidthTextMaxFontSize),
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
