package com.kintmin.presentation.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.floatingElevation

/**
 * 내용을 이 자리 밑까지 그려야 한다 — innerPadding 의 위쪽만 레이아웃에 주고, 아래쪽은 목록의
 * contentPadding 으로, 스크롤이면 끝의 Spacer 로 비운다.
 */
@Composable
fun BottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(FloatingExternalPadding),
        content = content,
    )
}

@Composable
fun BottomActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        // 글자 길이에 맞추면 선택 수가 바뀔 때마다 너비가 흔들린다.
        modifier = modifier
            .fillMaxWidth()
            .height(BottomActionButtonHeight),
        shape = BottomActionBarDefaults.buttonShape,
        enabled = enabled,
        colors = BottomActionBarDefaults.buttonColors(),
        elevation = BottomActionBarDefaults.buttonElevation(),
        onClick = onClick,
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val FloatingExternalPadding = 16.dp
private val BottomActionButtonHeight = 48.dp

object BottomActionBarDefaults {
    val buttonShape = CircleShape

    // 기본 비활성 바탕은 반투명이라 목록 위에 뜨면 아래 행이 비친다.
    @Composable
    fun buttonColors(): ButtonColors = ButtonDefaults.buttonColors(
        disabledContainerColor = MaterialTheme.colorScheme.surface,
        disabledContentColor = JellyTubeTheme.colors.contentDisabled,
    )

    @Composable
    fun buttonElevation(): ButtonElevation = ButtonDefaults.buttonElevation(
        defaultElevation = floatingElevation,
        pressedElevation = floatingElevation,
        disabledElevation = floatingElevation,
    )
}

@Preview
@Composable
fun BottomActionBarPreview() {
    JellyTubeTheme {
        BottomActionBar {
            BottomActionButton(
                text = "3곡 플레이리스트에서 빼기",
                onClick = {},
            )
        }
    }
}
