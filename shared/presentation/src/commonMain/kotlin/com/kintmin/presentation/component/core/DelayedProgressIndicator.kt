package com.kintmin.presentation.component.core

import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** 금방 끝나는 일에 잠깐 번쩍이지 않도록 [DELAY] 가 지나도 안 끝났을 때만 그린다. */
@Composable
fun DelayedProgressIndicator(
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 4.dp,
) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(DELAY)
        isVisible = true
    }
    if (isVisible) CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, modifier = modifier, strokeWidth = strokeWidth)
}

private val DELAY = 500.milliseconds

@Preview
@Composable
private fun DelayedProgressIndicatorPreview() {
    JellyTubeTheme {
        DelayedProgressIndicator()
    }
}
