package com.kintmin.presentation.ui.listening_mode.texts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.app_setting.ListeningModeTexts
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.destructiveContent
import com.kintmin.presentation.ui.common.DialogButtonRow
import com.kintmin.presentation.ui.common.DialogColumn
import com.kintmin.presentation.ui.common.JellyTubeDialog
import com.kintmin.presentation.ui.common.UnderlineTextField

/** 고칠 글씨. [id] 가 null 이면 새로 넣는다. */
data class ListeningModeTextDialogTarget(val id: Long?, val content: String)

/** 글씨는 끄는 표시가 없어 지우는 것도 여기서 한다. */
@Composable
fun ListeningModeTextDialog(
    target: ListeningModeTextDialogTarget?,
    onDismiss: () -> Unit,
    onConfirm: (content: String) -> Unit,
    onRemove: () -> Unit,
) {
    if (target == null) return
    var content by remember(target) { mutableStateOf(target.content) }

    JellyTubeDialog(showDialog = true, onDismiss = onDismiss, modifier = Modifier.imePadding()) {
        Box {
            DialogColumn(title = if (target.id == null) "글씨 넣기" else "글씨 고치기") {
                UnderlineTextField(
                    label = null,
                    value = content,
                    onValueChange = { content = it },
                    textStyle = MaterialTheme.typography.titleMedium,
                    placeholder = "표지 위에 띄울 한 줄",
                    singleLine = true,
                    maxLength = ListeningModeTexts.MAX_LENGTH,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                DialogButtonRow(
                    dismissText = "취소",
                    onDismiss = onDismiss,
                    confirmText = if (target.id == null) "넣기" else "저장",
                    confirmEnabled = content.isNotBlank(),
                    onConfirm = { onConfirm(content) },
                )
            }
            // 고치려고 연 자리라 지우기는 저장에서 가장 먼 제목 줄 끝에 둔다.
            if (target.id != null) {
                IconButton(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                ) {
                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = "이 글씨 지우기", tint = destructiveContent)
                }
            }
        }
    }
}

@Preview
@Composable
private fun ListeningModeTextDialogPreview() {
    JellyTubeTheme {
        ListeningModeTextDialog(
            target = ListeningModeTextDialogTarget(id = 1, content = "비 오는 밤"),
            onDismiss = {},
            onConfirm = {},
            onRemove = {},
        )
    }
}
