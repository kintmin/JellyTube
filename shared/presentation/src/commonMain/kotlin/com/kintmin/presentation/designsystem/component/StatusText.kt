package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        textAlign = TextAlign.Center,
    )
}

@Preview
@Composable
private fun StatusTextPreview() {
    JellyTubeTheme {
        StatusText(text = "보내는 기기를 찾는 중입니다.")
    }
}
