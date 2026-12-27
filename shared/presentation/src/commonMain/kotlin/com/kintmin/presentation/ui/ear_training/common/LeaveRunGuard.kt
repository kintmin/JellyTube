package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog

/** 나가면 풀던 것을 잃을 때([losesProgress]) 먼저 묻는다. [content] 는 나가기를 받아 뒤로 버튼에 단다. */
@Composable
internal fun LeaveRunGuard(
    losesProgress: Boolean,
    title: String,
    message: String,
    onAsk: () -> Unit,
    onLeave: () -> Unit,
    content: @Composable (leave: () -> Unit) -> Unit,
) {
    var isDialogVisible by rememberSaveable { mutableStateOf(false) }
    val leave = {
        if (losesProgress) {
            onAsk()
            isDialogVisible = true
        } else {
            onLeave()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = losesProgress,
    ) {
        leave()
    }
    content(leave)
    JellyTubeConfirmDialog(
        showDialog = isDialogVisible,
        title = title,
        message = message,
        dismissText = "계속하기",
        confirmText = "그만하기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onLeave,
        onDismiss = { isDialogVisible = false },
    )
}

@Preview
@Composable
private fun LeaveRunGuardPreview() {
    JellyTubeTheme {
        LeaveRunGuard(losesProgress = true, title = "연습을 그만할까요?", message = "", onAsk = {}, onLeave = {}) { leave ->
            TextButton(onClick = leave) { Text("나가기") }
        }
    }
}
