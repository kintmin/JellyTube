package com.kintmin.presentation.ui.karaoke_pitch_edit.view

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowLeft
import androidx.compose.material.icons.rounded.ArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private const val FINE_STEP_MS = 1L
private const val COARSE_STEP_MS = 10L

/** 누르고 있으면 이만큼 기다린 뒤 [REPEAT_INTERVAL] 마다 되풀이한다. */
private val REPEAT_DELAY = 400.milliseconds
private val REPEAT_INTERVAL = 80.milliseconds

/** 모델이 원곡보다 조금 이르거나 늦게 잡은 곡을 맞춘다. 판정 기준을 함께 적어 어느 쪽인지 고민하지 않게 한다. */
@Composable
fun KaraokePitchEditShiftRow(
    modifier: Modifier,
    shiftedMs: Long,
    enabled: Boolean,
    onShift: (deltaMs: Long) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = screenHorizontalMargin, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 양 끝 글자 폭이 달라 가운데 글자를 남은 칸 가운데에 두면 화면 가운데에서 벗어난다
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                modifier = Modifier.align(Alignment.CenterStart),
                text = "전체 밀기",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 96.dp),
                text = "가이드음이 먼저 들리면 뒤로",
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                modifier = Modifier.align(Alignment.CenterEnd),
                text = when {
                    shiftedMs > 0 -> "뒤로 ${shiftedMs}ms"
                    shiftedMs < 0 -> "앞으로 ${abs(shiftedMs)}ms"
                    else -> "그대로"
                },
                style = MaterialTheme.typography.labelLarge,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(-COARSE_STEP_MS, -FINE_STEP_MS, FINE_STEP_MS, COARSE_STEP_MS).forEach { deltaMs ->
                ShiftButton(
                    modifier = Modifier.weight(1f),
                    deltaMs = deltaMs,
                    description = if (deltaMs < 0) "${-deltaMs}ms 앞으로" else "${deltaMs}ms 뒤로",
                    enabled = enabled,
                ) { onShift(deltaMs) }
            }
        }
    }
}

/** 한 번 누르면 한 번, 누르고 있으면 되풀이한다. 되풀이한 뒤 손을 떼면 클릭으로 한 번 더 세지 않는다. */
@Composable
private fun ShiftButton(
    modifier: Modifier,
    deltaMs: Long,
    description: String,
    enabled: Boolean,
    onShift: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnShift by rememberUpdatedState(onShift)
    var hasRepeated by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (!isPressed) return@LaunchedEffect
        hasRepeated = false
        delay(REPEAT_DELAY)
        hasRepeated = true
        while (true) {
            currentOnShift()
            delay(REPEAT_INTERVAL)
        }
    }

    OutlinedButton(
        modifier = modifier.semantics { contentDescription = description },
        onClick = { if (hasRepeated) hasRepeated = false else onShift() },
        enabled = enabled,
        colors = JellyTubeButtonColors.secondary(),
        contentPadding = PaddingValues(horizontal = 4.dp),
        interactionSource = interactionSource,
    ) {
        // ◀▶ 글자는 기기 글꼴이 이모지로 그리기도 해서 아이콘으로 그린다
        if (deltaMs < 0) Icon(imageVector = Icons.Rounded.ArrowLeft, contentDescription = null)
        Text(text = "${abs(deltaMs)}ms", maxLines = 1)
        if (deltaMs > 0) Icon(imageVector = Icons.Rounded.ArrowRight, contentDescription = null)
    }
}

@Preview
@Composable
private fun KaraokePitchEditShiftRowPreview() {
    JellyTubeTheme {
        KaraokePitchEditShiftRow(
            modifier = Modifier,
            shiftedMs = 30,
            enabled = true,
            onShift = {},
        )
    }
}
