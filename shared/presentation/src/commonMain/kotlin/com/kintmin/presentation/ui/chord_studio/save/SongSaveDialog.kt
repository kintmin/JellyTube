package com.kintmin.presentation.ui.chord_studio.save

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Piano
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
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.common.flattenNewlines
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.presentation.component.core.dialog.DialogButtonRow
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import com.kintmin.presentation.component.core.text_field.UnderlineTextField
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import kotlin.time.Duration.Companion.milliseconds

/** [saving] 이 null 이면 보이지 않는다. 이름은 채워진 채로 열려, 바로 저장할 수 있게 키보드를 먼저 띄우지 않는다. */
@Composable
internal fun SongSaveDialog(
    saving: ChordStudioUiState.Saving?,
    onDismiss: () -> Unit,
    onSave: (name: String) -> Unit,
    onEditNotes: (name: String) -> Unit,
) {
    JellyTubeDialog(
        showDialog = saving != null,
        onDismiss = onDismiss,
        modifier = Modifier.imePadding(),
        dismissOnClickOutside = false,
    ) {
        if (saving == null) return@JellyTubeDialog
        var name by remember { mutableStateOf(saving.initialName) }

        // 가로에서 키보드가 올라오면 남는 높이가 입력칸 하나 남짓이다. 스크롤로 입력칸과 버튼에 닿게 한다.
        DialogColumn(title = "곡으로 저장", modifier = Modifier.verticalScroll(rememberScrollState())) {
            UnderlineTextField(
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
            Text(
                modifier = Modifier.padding(top = 16.dp),
                text = "${saving.lengthMs.milliseconds.to_hh_colon_mm_colon_ss()} 길이의 곡이 됩니다. 저장한 뒤에도 다시 고칠 수 있습니다.",
                style = MaterialTheme.typography.bodyMedium,
            )
            AccentTextButton(
                // 글자 버튼의 안쪽 여백만큼 당겨 위의 글과 왼쪽을 맞춘다.
                modifier = Modifier.padding(top = 4.dp).offset(x = (-8).dp),
                text = "음표 직접 고치기",
                icon = Icons.Rounded.Piano,
                onClick = { onEditNotes(name.ifBlank { saving.initialName }) },
            )
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = "저장",
                confirmEnabled = name.isNotBlank(),
                onConfirm = { onSave(name) },
            )
        }
    }
}

@Preview
@Composable
private fun SongSaveDialogPreview() {
    JellyTubeTheme {
        SongSaveDialog(
            saving = ChordStudioUiState.Saving(ChordSample.Single(ChordKind.MAJOR), initialName = "비 오는 창가", lengthMs = 114_000),
            onDismiss = {},
            onSave = {},
            onEditNotes = {},
        )
    }
}
