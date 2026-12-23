package com.kintmin.presentation.ui.audio_add.melody_shelf

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import com.kintmin.domain.common.flattenNewlines
import com.kintmin.presentation.component.core.dialog.DialogButtonRow
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import com.kintmin.presentation.component.core.text_field.UnderlineTextField

/** 이름은 채워진 채로 열린다. 바로 만들 수 있게 키보드를 먼저 띄우지 않는다. */
@Composable
internal fun MelodyNameDialog(
    data: MelodyShelfUiState.NameDialog?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    JellyTubeDialog(showDialog = data != null, onDismiss = onDismiss, dismissOnClickOutside = false) {
        if (data == null) return@JellyTubeDialog
        var name by remember { mutableStateOf(data.initialName) }
        val isValid = name.isNotBlank()

        // 가로에서 키보드가 올라오면 남는 높이가 입력칸 하나 남짓이다. 스크롤로 입력칸과 버튼에 닿게 한다.
        DialogColumn(
            title = if (data.projectId == null) "멜로디 만들기" else "이름 바꾸기",
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            UnderlineTextField(
                label = "프로젝트 이름",
                value = name,
                onValueChange = { name = it.flattenNewlines() },
                textStyle = MaterialTheme.typography.titleMedium,
                placeholder = "이름 입력",
                singleLine = false,
                maxLength = AudioMediaTextLimit.MAX_NAME_LENGTH,
                errorMessage = if (isValid) null else "이름을 입력해 주세요",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (isValid) onConfirm(name) }),
            )
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = if (data.projectId == null) "만들기" else "바꾸기",
                confirmEnabled = isValid,
                onConfirm = { onConfirm(name) },
            )
        }
    }
}

@Preview
@Composable
private fun MelodyNameDialogPreview() {
    JellyTubeTheme {
        MelodyNameDialog(
            data = MelodyShelfUiState.NameDialog(projectId = null, initialName = "새 멜로디 1"),
            onDismiss = {},
            onConfirm = {},
        )
    }
}
