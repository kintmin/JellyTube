package com.kintmin.presentation.component.dialog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.core.dialog.DialogButtonRow
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme

/**
 * 고친 것이 있는 편집 화면을 나갈 때 묻는다. 버리기는 되돌릴 수 없어 취소·저장과 떨어진 왼쪽 끝에 둔다.
 * [onSave] 는 [saveText] 가 말하는 저장을 한다 — 끝나면 화면이 스스로 닫힌다.
 */
@Composable
fun EditExitDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    isSaveEnabled: Boolean = true,
    saveText: String = "저장",
) {
    JellyTubeDialog(
        showDialog = isShow,
        onDismiss = onDismiss,
    ) {
        DialogColumn(title = "편집 나가기") {
            Text(
                text = "${saveText}하지 않고 나가면 편집한 내용이 사라집니다.",
                style = MaterialTheme.typography.bodyMedium,
            )
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = saveText,
                onConfirm = onSave,
                confirmEnabled = isSaveEnabled,
                startAction = {
                    // 좁은 폰에서도 세 버튼이 한 줄에 들도록 안쪽 여백을 줄인다
                    Button(
                        colors = JellyTubeButtonColors.destructive(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        onClick = {
                            onDismiss()
                            onDiscard()
                        },
                    ) {
                        Text(text = "버리기", maxLines = 1)
                    }
                },
            )
        }
    }
}

@Preview
@Composable
private fun EditExitDialogPreview() {
    JellyTubeTheme {
        EditExitDialog(
            isShow = true,
            onDismiss = {},
            onDiscard = {},
            onSave = {},
        )
    }
}
