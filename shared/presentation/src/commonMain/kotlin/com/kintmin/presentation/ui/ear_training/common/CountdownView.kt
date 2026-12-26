package com.kintmin.presentation.ui.ear_training.common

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

private val NUMBER_SIZE = 104.dp
private val START_SIZE = 56.dp

/** 나타나는 쪽이 길면 숫자가 들리는 박보다 늦어 보인다. */
private const val FADE_IN_MILLIS = 120
private const val SETTLE_MILLIS = 280
private const val EXIT_MILLIS = 240
private const val BEAT_EXIT_SCALE = 0.6f

/** 예비 박을 거꾸로 센 수. [countdown] 이 0 이면 문제가 시작하는 박이고, null 이면 아무것도 보이지 않는다. */
@Composable
internal fun CountdownView(countdown: Int?, modifier: Modifier = Modifier) {
    BeatPulseView(
        // 읽어 주면 들을 소리와 겹친다.
        modifier = modifier.clearAndSetSemantics {},
        beat = countdown,
        // 숫자는 물러나고 "시작" 은 퍼지며 사라진다.
        exitScaleOf = { if (it == 0) 1.4f else BEAT_EXIT_SCALE },
    ) { shown ->
        val isStart = shown == 0
        BeatNumberText(text = if (isStart) "시작" else "$shown", isEmphasized = isStart, size = if (isStart) START_SIZE else NUMBER_SIZE)
    }
}

/** [beat] 이 바뀔 때마다 박에 맞춰 나타나고 물러난다. null 이면 아무것도 보이지 않는다. */
@Composable
internal fun <T : Any> BeatPulseView(
    beat: T?,
    modifier: Modifier = Modifier,
    exitScaleOf: (T) -> Float = { BEAT_EXIT_SCALE },
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        modifier = modifier,
        targetState = beat,
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val enter = fadeIn(tween(FADE_IN_MILLIS)) +
                scaleIn(tween(SETTLE_MILLIS, easing = LinearOutSlowInEasing), initialScale = 1.5f)
            val exit = fadeOut(tween(EXIT_MILLIS)) +
                scaleOut(tween(EXIT_MILLIS), targetScale = initialState?.let(exitScaleOf) ?: BEAT_EXIT_SCALE)
            enter togetherWith exit using SizeTransform(clip = false)
        },
    ) { shown ->
        if (shown != null) content(shown)
    }
}

@Composable
internal fun BeatNumberText(text: String, isEmphasized: Boolean, size: Dp = NUMBER_SIZE) {
    Text(
        text = text,
        // 글자 크기 설정을 따라 커지면 아래의 칸을 더 가린다.
        fontSize = with(LocalDensity.current) { size.toSp() },
        style = MaterialTheme.typography.displayLarge,
        color = if (isEmphasized) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
    )
}

@Preview
@Composable
private fun CountdownViewPreview() {
    JellyTubeTheme { CountdownView(countdown = 3) }
}
