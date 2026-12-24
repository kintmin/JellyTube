package com.kintmin.presentation.ui.ear_training.rhythm_test

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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

private val NUMBER_SIZE = 104.dp
private val START_SIZE = 56.dp

/** 나타나는 쪽이 길면 숫자가 들리는 박보다 늦어 보인다. */
private const val FADE_IN_MILLIS = 120
private const val SETTLE_MILLIS = 280
private const val EXIT_MILLIS = 240

/** 예비 박을 거꾸로 센 수. [countdown] 이 0 이면 문제가 시작하는 박이고, null 이면 아무것도 보이지 않는다. */
@Composable
internal fun CountdownView(countdown: Int?, modifier: Modifier = Modifier) {
    AnimatedContent(
        // 읽어 주면 들을 소리와 겹친다.
        modifier = modifier.clearAndSetSemantics {},
        targetState = countdown,
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val enter = fadeIn(tween(FADE_IN_MILLIS)) +
                scaleIn(tween(SETTLE_MILLIS, easing = LinearOutSlowInEasing), initialScale = 1.5f)
            // 숫자는 물러나고 "시작" 은 퍼지며 사라진다.
            val exit = fadeOut(tween(EXIT_MILLIS)) +
                scaleOut(tween(EXIT_MILLIS), targetScale = if (initialState == 0) 1.4f else 0.6f)
            enter togetherWith exit using SizeTransform(clip = false)
        },
    ) { shown ->
        if (shown != null) CountdownText(shown)
    }
}

@Composable
private fun CountdownText(countdown: Int) {
    val isStart = countdown == 0
    Text(
        text = if (isStart) "시작" else "$countdown",
        // 글자 크기 설정을 따라 커지면 아래의 칸을 더 가린다.
        fontSize = with(LocalDensity.current) { (if (isStart) START_SIZE else NUMBER_SIZE).toSp() },
        style = MaterialTheme.typography.displayLarge,
        color = if (isStart) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
    )
}

@Preview
@Composable
private fun CountdownViewPreview() {
    JellyTubeTheme { CountdownView(countdown = 3) }
}
