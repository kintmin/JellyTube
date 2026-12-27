package com.kintmin.presentation.ui.melody_edit.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import com.kintmin.domain.common.flattenNewlines
import com.kintmin.presentation.component.core.dialog.DialogButtonRow
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.DialogRadioRow
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import com.kintmin.presentation.component.core.text_field.UnderlineTextField

/** [hasOriginalSong] 이면 원래 곡을 바꿀지 새 곡을 만들지 묻고, 아니면 제목만 받는다. */
@Composable
fun MelodySaveDialog(
    isShow: Boolean,
    defaultName: String,
    hasOriginalSong: Boolean,
    hasAudioEdit: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newMediaName: String?) -> Unit,
) {
    JellyTubeDialog(
        showDialog = isShow,
        onDismiss = onDismiss,
        modifier = Modifier.imePadding(),
    ) {
        var isReplacing by remember { mutableStateOf(hasOriginalSong) }
        var name by remember { mutableStateOf(defaultName) }

        DialogColumn(
            title = "곡으로 저장",
            // 키보드가 올라와 남은 높이보다 내용이 길면 스크롤해서 입력칸과 버튼을 볼 수 있게 한다
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "저장한 뒤에도 프로젝트를 다시 열어 고칠 수 있습니다.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (hasOriginalSong) {
                Column(modifier = Modifier.selectableGroup()) {
                    DialogRadioRow(
                        isSelected = isReplacing,
                        title = "원래 곡 바꾸기",
                        description = "플레이리스트와 감상 기록이 그대로 이어집니다." +
                            if (hasAudioEdit) " 음원 편집에서 저장하거나 임시 저장한 것은 지워집니다." else "",
                        onClick = { isReplacing = true },
                    )
                    DialogRadioRow(
                        isSelected = !isReplacing,
                        title = "새 곡으로 저장",
                        description = "원래 곡은 그대로 두고 곡이 하나 더 생깁니다.",
                        onClick = { isReplacing = false },
                    )
                }
            }
            if (!isReplacing) {
                UnderlineTextField(
                    modifier = Modifier.padding(top = 16.dp),
                    label = "곡 제목",
                    value = name,
                    onValueChange = { name = it.flattenNewlines() },
                    textStyle = MaterialTheme.typography.titleMedium,
                    placeholder = "제목 입력",
                    singleLine = false,
                    maxLength = AudioMediaTextLimit.MAX_NAME_LENGTH,
                    errorMessage = if (name.isBlank()) "제목을 입력해 주세요" else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
            }
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = "저장",
                confirmEnabled = isReplacing || name.isNotBlank(),
                onConfirm = { onConfirm(if (isReplacing) null else name.trim()) },
            )
        }
    }
}

@Preview
@Composable
private fun MelodySaveDialogPreview() {
    JellyTubeTheme {
        MelodySaveDialog(
            isShow = true,
            defaultName = "새 멜로디 1",
            hasOriginalSong = true,
            hasAudioEdit = true,
            onDismiss = {},
            onConfirm = {},
        )
    }
}
