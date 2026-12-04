package com.kintmin.presentation.ui.listening_mode

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

private val BURN_IN_SHIFT_INTERVAL = 2.minutes
private val BURN_IN_SHIFT_STEP = 3.dp

/** 가운데를 중심으로 한 칸씩 도는 3×3 격자. 한 바퀴에 모든 자리를 한 번씩 지난다. */
private val BURN_IN_PATTERN = listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)

internal fun burnInShiftAt(step: Int): DpOffset {
    val (x, y) = BURN_IN_PATTERN[step.mod(BURN_IN_PATTERN.size)]
    return DpOffset(BURN_IN_SHIFT_STEP * x, BURN_IN_SHIFT_STEP * y)
}

/** 같은 글자와 테두리가 몇 시간씩 같은 픽셀에 남지 않게 화면 전체를 조금씩 옮긴다. */
@Composable
internal fun rememberBurnInShift(): DpOffset {
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(BURN_IN_SHIFT_INTERVAL)
            step++
        }
    }
    return burnInShiftAt(step)
}
