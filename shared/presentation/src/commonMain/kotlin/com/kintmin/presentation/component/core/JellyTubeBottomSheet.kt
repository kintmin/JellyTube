package com.kintmin.presentation.component.core

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.zIndex
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.screen.PlatformBottomSheetSystemBarEffect

val SheetDragHandleHeight = 48.dp

/** 중간 높이에 멈추지 않는다 — 멈추면 같은 시트가 내용 길이에 따라 반만 뜨기도 한다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JellyTubeBottomSheet(
    onDismissRequest: () -> Unit,
    sheetGesturesEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = sheetGesturesEnabled,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        // 손잡이의 기본색은 흐린 onSurfaceVariant 라 본문 밝기로 맞춘다.
        dragHandle = {
            Box(modifier = Modifier.height(SheetDragHandleHeight), contentAlignment = Alignment.Center) {
                BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurface)
            }
        },
    ) {
        PlatformBottomSheetSystemBarEffect(lightNavigationBarIcons = false)
        content()
    }
}

/** 시트의 첫 내용을 손잡이 밑까지 올려 시트의 맨 위부터 채운다. */
fun Modifier.fillUnderDragHandle(): Modifier = zIndex(-1f).layout { measurable, constraints ->
    val raised = SheetDragHandleHeight.roundToPx()
    val placeable = measurable.measure(constraints.offset(vertical = raised))
    layout(placeable.width, placeable.height - raised) { placeable.place(0, -raised) }
}

/**
 * 시트 안의 목록이 끝에 닿은 뒤 남은 스크롤과 튕김을 시트에 넘기지 않는다. 넘기면 목록을 위로 되돌리던
 * 손짓이 시트를 끌어내려 닫는다. 시트는 손잡이로만 끌린다.
 */
fun Modifier.keepScrollInsideSheet(): Modifier = nestedScroll(ScrollToSheetBlocker)

private object ScrollToSheetBlocker : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

@Preview
@Composable
private fun JellyTubeBottomSheetPreview() {
    JellyTubeTheme {
        JellyTubeBottomSheet(onDismissRequest = {}) {
            Text(
                modifier = Modifier.padding(16.dp),
                text = "바텀시트 내용",
            )
        }
    }
}
