package com.kintmin.presentation.ui.audio_media_detail.dialog

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.domain.karaoke_number.rule.KaraokeNumberInput
import com.kintmin.presentation.designsystem.component.dialog.DialogButtonRow
import com.kintmin.presentation.designsystem.component.dialog.DialogColumn
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeDialog
import com.kintmin.presentation.designsystem.component.text_field.UnderlineTextField
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun KaraokeNumberInputDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    JellyTubeDialog(
        showDialog = isShow,
        onDismiss = onDismiss,
        dismissOnClickOutside = false,
    ) {
        var input by remember { mutableStateOf("") }
        var hasEdited by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        val number = KaraokeNumberInput.normalize(input)
        val submit = {
            hasEdited = true
            if (number != null) {
                onSubmit(number)
                onDismiss()
            }
        }

        DialogColumn(title = "TJ 노래방 번호", modifier = Modifier.verticalScroll(rememberScrollState())) {
            UnderlineTextField(
                modifier = Modifier.focusRequester(focusRequester),
                label = "번호",
                value = input,
                onValueChange = { newText ->
                    hasEdited = true
                    input = newText
                },
                textStyle = MaterialTheme.typography.titleMedium,
                placeholder = "노래방 책이나 리모컨의 번호",
                singleLine = true,
                maxLength = KaraokeNumberInput.MAX_LENGTH,
                errorMessage = "숫자로 입력해 주세요".takeIf { hasEdited && number == null },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = "연동",
                confirmEnabled = number != null,
                onConfirm = { submit() },
            )
        }
    }
}

@Preview
@Composable
private fun KaraokeNumberInputDialogPreview() {
    JellyTubeTheme {
        KaraokeNumberInputDialog(
            isShow = true,
            onDismiss = {},
            onSubmit = {},
        )
    }
}
