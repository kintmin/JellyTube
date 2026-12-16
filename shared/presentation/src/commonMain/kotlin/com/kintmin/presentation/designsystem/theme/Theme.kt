package com.kintmin.presentation.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.kintmin.presentation.designsystem.theme.color.DarkColorScheme
import com.kintmin.presentation.designsystem.theme.color.DarkJellyTubeColors
import com.kintmin.presentation.designsystem.theme.color.JellyTubeColors

@Composable
fun JellyTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

object JellyTubeTheme {
    // 테마가 하나라 고정값이지만 Composable 로 둔다. 테마가 늘어도 부르는 쪽은 그대로다.
    val colors: JellyTubeColors
        @Composable @ReadOnlyComposable get() = DarkJellyTubeColors
}
