package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth

/**
 * [previous] 에서 [growth] 로 자라며 새로 만난 생물이 있으면, 마쳤거나([isFinished]) 그만두고 나갈 때 그것부터 하나씩 보여 준다.
 * [content] 는 나가기를 받는다.
 */
@Composable
internal fun NewCreatureGate(
    previous: SeaCreatureGrowth?,
    growth: SeaCreatureGrowth?,
    isFinished: Boolean,
    onLeave: () -> Unit,
    onStartScene: (CueSound) -> Unit,
    onSkipScene: () -> Unit,
    onClickShare: (SeaCreatureGrowth) -> Unit,
    content: @Composable (leave: () -> Unit) -> Unit,
) {
    var lastShown by rememberSaveable { mutableStateOf<SeaCreature?>(null) }
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    val met = if (previous == null || growth == null) emptyList() else growth.creaturesMetSince(previous)
    val next = met.firstOrNull { creature -> lastShown.let { it == null || it < creature } }
    if (next == null || growth == null || !(isFinished || isLeaving)) {
        // 안의 화면이 묻지 않는 뒤로 가기는 여기까지 온다. 놓치면 만난 생물을 보지 못하고 나간다.
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = next != null,
        ) {
            isLeaving = true
        }
        content { if (next == null) onLeave() else isLeaving = true }
        return
    }
    // 나가는 동안에 풀던 화면이 다시 보이지 않게, 마지막 것을 보인 채로 나간다.
    val onContinue = { if (isLeaving && next == met.last()) onLeave() else lastShown = next }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = onContinue,
    )
    key(next) {
        NewCreatureView(
            creature = next,
            onStart = onStartScene,
            onSkip = onSkipScene,
            onClickShare = { onClickShare(growth) }.takeIf { next == met.last() },
            onClickContinue = onContinue,
        )
    }
}

@Preview
@Composable
private fun NewCreatureGatePreview() {
    JellyTubeTheme {
        NewCreatureGate(
            previous = SeaCreatureGrowth(240),
            growth = SeaCreatureGrowth(252),
            isFinished = true,
            onLeave = {},
            onStartScene = {},
            onSkipScene = {},
            onClickShare = {},
        ) { leave -> TextButton(onClick = leave) { Text("나가기") } }
    }
}
