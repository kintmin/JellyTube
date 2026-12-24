package com.kintmin.presentation.ui.ear_training.rhythm_test

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

private val COUNTDOWN_SIZE = 168.dp
private val NUMBER_SIZE = 104.dp
private val START_SIZE = 56.dp

/** 예비 박을 거꾸로 센 수. [countdown] 이 0 이면 문제가 시작하는 박이다. */
@Composable
internal fun CountdownView(countdown: Int, modifier: Modifier = Modifier) {
    val isStart = countdown == 0
    Box(
        // 누를 수 있는 면으로 두면 아래의 칸이 눌리지 않고, 읽어 주면 들을 소리와 겹친다.
        modifier = modifier
            .size(COUNTDOWN_SIZE)
            .background(if (isStart) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.overlayScrimStrong, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isStart) "시작" else "$countdown",
            // 글자 크기 설정을 따라 커지면 원을 벗어난다.
            fontSize = with(LocalDensity.current) { (if (isStart) START_SIZE else NUMBER_SIZE).toSp() },
            style = MaterialTheme.typography.displayLarge,
            color = if (isStart) MaterialTheme.colorScheme.onTertiary else JellyTubeTheme.colors.overlayContent,
        )
    }
}

@Preview
@Composable
private fun CountdownViewPreview() {
    JellyTubeTheme { CountdownView(countdown = 3) }
}
