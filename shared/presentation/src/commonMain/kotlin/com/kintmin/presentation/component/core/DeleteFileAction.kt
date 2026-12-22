package com.kintmin.presentation.component.core

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 상단바 오른쪽의 파일 삭제 버튼. 지우는 동안에는 진행 표시로 바뀐다. */
@Composable
fun DeleteFileAction(
    onClick: () -> Unit,
    isDeleting: Boolean = false,
) {
    if (isDeleting) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                color = JellyTubeProgressIndicatorDefaults.color,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )
        }
        return
    }
    // 휴지통만 두면 "플레이리스트에서 빼기" 로 읽힐 수 있어 글자로 못 박는다.
    TextButton(
        modifier = Modifier.padding(end = 4.dp),
        colors = JellyTubeButtonColors.destructiveText(),
        onClick = onClick,
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
        )
        Text(
            modifier = Modifier.padding(start = 4.dp),
            text = "파일 삭제",
        )
    }
}

@Preview
@Composable
private fun DeleteFileActionPreview() {
    JellyTubeTheme {
        Row {
            DeleteFileAction(onClick = {})
            DeleteFileAction(onClick = {}, isDeleting = true)
        }
    }
}
