package com.kintmin.presentation.ui.listening_mode.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry

/**
 * 화면 밖으로 나가지 않게 끌어 맞추는 것은 받는 쪽이 한다.
 *
 * @param onResize 손잡이를 잡은 뒤 끈 누적 거리(px). 잡을 때의 크기에서 다시 계산하라고 누적으로 준다.
 */
@Composable
fun ListeningModeEditablePanel(
    panel: ListeningModePanel,
    screen: IntSize,
    isEditing: Boolean,
    label: String,
    onMove: (dxPx: Float, dyPx: Float) -> Unit,
    onResizeStart: () -> Unit,
    onResize: (totalDxPx: Float, totalDyPx: Float) -> Unit,
    onGestureEnd: () -> Unit,
    onHeightChanged: (heightPx: Int) -> Unit,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val move by rememberUpdatedState(onMove)
    val resizeStart by rememberUpdatedState(onResizeStart)
    val resize by rememberUpdatedState(onResize)
    val end by rememberUpdatedState(onGestureEnd)
    val click by rememberUpdatedState(onClick)
    var resizeTotal by remember { mutableStateOf(Offset.Zero) }
    val outline = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .offset { IntOffset((panel.x * screen.width).toInt(), (panel.y * screen.height).toInt()) }
            .width(with(density) { (panel.width * screen.width).toDp() })
            .onSizeChanged { onHeightChanged(it.height) },
    ) {
        content()
        if (isEditing) {
            // 편집 중에는 판 안의 재생바·버튼이 끌기를 먼저 먹지 않게 위에 덮는다.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectDragGestures(onDragEnd = { end() }, onDragCancel = { end() }) { change, amount ->
                            change.consume()
                            move(amount.x, amount.y)
                        }
                    }
                    .pointerInput(Unit) { detectTapGestures { click?.invoke() } }
                    .drawWithContent {
                        val inset = 4.dp.toPx()
                        drawRoundRect(
                            color = outline,
                            topLeft = Offset(-inset, -inset),
                            size = size.copy(width = size.width + inset * 2, height = size.height + inset * 2),
                            cornerRadius = CornerRadius(20.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))),
                        )
                    },
            )
            Text(
                text = label,
                color = MaterialTheme.colorScheme.surface,
                fontSize = 12.sp,
                modifier = Modifier
                    .offset(y = (-30).dp)
                    .background(outline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 14.dp, y = 14.dp)
                    // 손가락으로 잡을 만한 크기다. 그려지는 동그라미는 그 안에서 작다.
                    .size(48.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                resizeTotal = Offset.Zero
                                resizeStart()
                            },
                            onDragEnd = { end() },
                            onDragCancel = { end() },
                        ) { change, amount ->
                            change.consume()
                            resizeTotal += amount
                            resize(resizeTotal.x, resizeTotal.y)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(28.dp).background(outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "$label 크기 바꾸기",
                        tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ListeningModeEditablePanelPreview() {
    JellyTubeTheme {
        ListeningModeEditablePanel(
            panel = ListeningModePanel(x = 0.1f, y = 0.2f, width = 0.6f),
            screen = IntSize(800, 400),
            isEditing = true,
            label = "재생바",
            onMove = { _, _ -> },
            onResizeStart = {},
            onResize = { _, _ -> },
            onGestureEnd = {},
            onHeightChanged = {},
        ) {
            GlassPlate(registry = rememberGlassPlateRegistry(), key = "preview", cornerRadius = 26.dp) {
                Text(modifier = Modifier.padding(16.dp), text = "재생바", color = overlayContent)
            }
        }
    }
}
