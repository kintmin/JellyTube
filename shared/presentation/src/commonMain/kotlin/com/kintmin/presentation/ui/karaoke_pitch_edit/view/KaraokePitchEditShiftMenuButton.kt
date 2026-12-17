package com.kintmin.presentation.ui.karaoke_pitch_edit.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.JellyTubeDropdownMenu
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 낮은 창에서 전체 밀기를 버튼 뒤의 창에 넣는다. 곡마다 한 번 맞추는 일이라 음표 화면 높이를 내줄 만하지 않다. */
@Composable
fun KaraokePitchEditShiftMenuButton(
    shiftedMs: Long,
    enabled: Boolean,
    onShift: (deltaMs: Long) -> Unit,
) {
    var isShowShift by remember { mutableStateOf(false) }

    Box {
        TextButton(
            onClick = { isShowShift = true },
            enabled = enabled,
            colors = JellyTubeButtonColors.text(),
            contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(text = "전체 밀기")
        }
        JellyTubeDropdownMenu(
            expanded = isShowShift,
            onDismissRequest = { isShowShift = false },
        ) {
            // 가운데 안내 문구가 잘리지 않는 폭
            KaraokePitchEditShiftRow(
                modifier = Modifier.width(400.dp),
                shiftedMs = shiftedMs,
                enabled = enabled,
                onShift = onShift,
            )
        }
    }
}

@Preview
@Composable
private fun KaraokePitchEditShiftMenuButtonPreview() {
    JellyTubeTheme {
        KaraokePitchEditShiftMenuButton(
            shiftedMs = 30,
            enabled = true,
            onShift = {},
        )
    }
}
