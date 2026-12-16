package com.kintmin.presentation.designsystem.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.color.DIALOG_SCRIM_ALPHA
import com.kintmin.presentation.platform.screen.PlatformFullScreenDialog

@Composable
fun JellyTubeDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnClickOutside: Boolean = true,
    shape: Shape = MaterialTheme.shapes.large,
    scrimColor: Color = MaterialTheme.colorScheme.scrim.copy(alpha = DIALOG_SCRIM_ALPHA),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    tonalElevation: Dp = 0.dp,
    surfaceModifier: Modifier = Modifier
        // 가로에서 키보드가 올라오면 위아래 여백이 입력칸 자리를 먹는다
        .padding(horizontal = 24.dp, vertical = 8.dp)
        .widthIn(max = 560.dp)
        .fillMaxWidth(),
    content: @Composable () -> Unit,
) {
    if (!showDialog) return

    PlatformFullScreenDialog(onDismissRequest = onDismiss) {
        val interactionSource = remember { MutableInteractionSource() }
        val focusManager = LocalFocusManager.current

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        // 바깥을 눌러도 키보드가 안 내려가면 갇힌 느낌이 난다. 닫지 않는 경우에도 내린다.
                        focusManager.clearFocus()
                        if (dismissOnClickOutside) onDismiss()
                    },
                )
                // 창 전체를 덮으므로 가로에서 옆으로 선 내비게이션 바 밑까지 들어간다. 시스템 바와 키보드를 비킨다.
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = surfaceModifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {},
                ),
                shape = shape,
                color = containerColor,
                tonalElevation = tonalElevation,
            ) {
                content()
            }
        }
    }
}

object JellyTubeDialogDefaults {
    val contentPadding = 24.dp
    val titleSpacing = 16.dp
    val actionsSpacing = 24.dp

    val buttonSpacing = 8.dp
    // 파괴적 버튼과 간격을 벌려 반사적으로 눌리지 않게 한다.
    val destructiveButtonSpacing = 24.dp

    val dismissButtonPadding = PaddingValues(horizontal = 24.dp)
    val confirmButtonPadding = PaddingValues(horizontal = 32.dp)
}
