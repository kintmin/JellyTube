package com.kintmin.presentation.component.dialog

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeSelectionControlDefaults
import com.kintmin.domain.common.flattenNewlines
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.rule.PlaylistTextLimit
import com.kintmin.presentation.component.core.dialog.DialogButtonRow
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import com.kintmin.presentation.component.core.text_field.UnderlineTextField
import com.kintmin.designsystem.theme.JellyTubeTheme

/** [secretNames] 가 null 이면 비밀로 만드는 체크박스를 두지 않는다. 비밀모드가 꺼져 있을 때다. */
@Composable
fun PlaylistAddDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    existingNames: List<String>,
    makePlaylist: (title: String, type: PlaylistType) -> Unit,
    secretNames: List<String>? = null,
) {
    JellyTubeDialog(
        showDialog = showDialog,
        onDismiss = onDismiss,
        // 제목을 적는 중에 스크림을 잘못 눌러 입력이 날아가지 않게 한다. 취소로만 닫는다.
        dismissOnClickOutside = false,
    ) {
        var isSecret by remember { mutableStateOf(false) }
        var newPlaylistTitle by remember { mutableStateOf("") }
        // 열자마자 빈 칸을 에러로 칠하지 않는다. 손을 댄 뒤부터 말해 준다.
        var hasEdited by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        val trimmedTitle = newPlaylistTitle.trim()
        val errorMessage = when {
            trimmedTitle.isBlank() -> "제목을 입력해 주세요"
            trimmedTitle in existingNames || (isSecret && trimmedTitle in secretNames.orEmpty()) -> "같은 이름의 플레이리스트가 이미 있습니다"
            else -> null
        }
        val type = if (isSecret) PlaylistType.SECRET else PlaylistType.USER

        // 가로에서 키보드가 올라오면 남는 높이가 입력칸 하나 남짓이다. 스크롤로 입력칸과 버튼에 닿게 한다.
        DialogColumn(title = "새 플레이리스트", modifier = Modifier.verticalScroll(rememberScrollState())) {
            UnderlineTextField(
                modifier = Modifier.focusRequester(focusRequester),
                label = "제목",
                value = newPlaylistTitle,
                onValueChange = { newText ->
                    hasEdited = true
                    newPlaylistTitle = newText.flattenNewlines()
                },
                textStyle = MaterialTheme.typography.titleMedium,
                placeholder = "제목 입력",
                singleLine = false,
                maxLength = PlaylistTextLimit.MAX_TITLE_LENGTH,
                errorMessage = errorMessage.takeIf { hasEdited },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        hasEdited = true
                        if (errorMessage == null) {
                            makePlaylist(trimmedTitle, type)
                            onDismiss()
                        }
                    },
                ),
            )
            if (secretNames != null) SecretCheckRow(isSecret = isSecret, onChange = { isSecret = it })
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = "만들기",
                confirmEnabled = errorMessage == null,
                onConfirm = { makePlaylist(trimmedTitle, type) },
            )
        }
    }
}

@Composable
private fun SecretCheckRow(
    isSecret: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // clip 을 걸지 않는다. 48dp 로 넓혀 주는 터치 영역이 줄 높이로 잘린다.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .toggleable(
                value = isSecret,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onValueChange = onChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            modifier = Modifier.indication(interactionSource, ripple(bounded = false, radius = 20.dp)),
            checked = isSecret,
            onCheckedChange = null,
            colors = JellyTubeSelectionControlDefaults.checkboxColors(),
        )
        Text(
            modifier = Modifier.padding(start = 12.dp),
            text = "비밀 플레이리스트로 만들기",
            style = MaterialTheme.typography.bodyLarge,
            color = JellyTubeTheme.colors.contentSubtle,
        )
    }
}

@Preview
@Composable
private fun SecretCheckRowPreview() {
    JellyTubeTheme {
        SecretCheckRow(isSecret = true, onChange = {})
    }
}

@Preview
@Composable
fun PlaylistAddDialogPreview() {
    JellyTubeTheme {
        PlaylistAddDialog(
            showDialog = true,
            onDismiss = {},
            existingNames = listOf("운동할 때"),
            makePlaylist = { _, _ -> },
        )
    }
}

@Preview
@Composable
private fun PlaylistAddDialogSecretModePreview() {
    JellyTubeTheme {
        PlaylistAddDialog(
            showDialog = true,
            onDismiss = {},
            existingNames = listOf("운동할 때"),
            makePlaylist = { _, _ -> },
            secretNames = listOf("혼자 듣는 노래"),
        )
    }
}
