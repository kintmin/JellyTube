package com.kintmin.presentation.ui.listening_mode.texts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listening_mode.rule.ListeningModeTexts
import com.kintmin.presentation.designsystem.component.dialog.DialogButtonRow
import com.kintmin.presentation.designsystem.component.dialog.DialogColumn
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeDialog
import com.kintmin.presentation.designsystem.component.text_field.UnderlineTextField
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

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

    // 입력 중인 글씨를 잃지 않게 바깥을 눌러도 닫지 않는다. 가로 화면에서 끝까지 넓으면 한 줄 입력칸이 휑하다.
    JellyTubeDialog(
        showDialog = true,
        onDismiss = onDismiss,
        dismissOnClickOutside = false,
        surfaceModifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).widthIn(max = 480.dp).fillMaxWidth(),
    ) {
        DialogColumn(
            title = if (target.id == null) "글씨 넣기" else "글씨 고치기",
            // 가로에서 키보드가 올라오면 남는 높이가 입력칸 하나 남짓이다
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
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
                startAction = if (target.id == null) null else {
                    {
                        TextButton(
                            onClick = {
                                onRemove()
                                onDismiss()
                            },
                            colors = JellyTubeButtonColors.destructiveText(),
                        ) {
                            Text(text = "지우기", maxLines = 1)
                        }
                    }
                },
            )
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
