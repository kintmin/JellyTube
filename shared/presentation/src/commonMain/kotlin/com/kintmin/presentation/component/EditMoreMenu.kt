package com.kintmin.presentation.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu

/** 음원 편집과 썸네일 편집의 더보기 메뉴. [onClickSaveToDevice] 가 null 이면 그 항목이 없다. */
@Composable
fun EditMoreMenu(
    canSaveDraft: Boolean,
    canRevert: Boolean,
    onClickSaveDraft: () -> Unit,
    onClickRevert: () -> Unit,
    canSaveToDevice: Boolean = false,
    onClickSaveToDevice: (() -> Unit)? = null,
) {
    var isExpanded by remember { mutableStateOf(false) }
    // 상단 바 밖(가로의 떠 있는 조작부)에서도 메뉴가 버튼에 붙게 묶는다.
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                contentDescription = "더보기",
            )
        }
        JellyTubeDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("임시 저장하기") },
                enabled = canSaveDraft,
                onClick = {
                    isExpanded = false
                    onClickSaveDraft()
                },
            )
            if (onClickSaveToDevice != null) {
                DropdownMenuItem(
                    text = { Text("기기에 저장하기") },
                    enabled = canSaveToDevice,
                    onClick = {
                        isExpanded = false
                        onClickSaveToDevice()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("원본으로 되돌리기") },
                enabled = canRevert,
                colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                onClick = {
                    isExpanded = false
                    onClickRevert()
                },
            )
        }
    }
}

@Preview
@Composable
private fun EditMoreMenuPreview() {
    JellyTubeTheme {
        EditMoreMenu(canSaveDraft = true, canRevert = true, onClickSaveDraft = {}, onClickRevert = {})
    }
}
