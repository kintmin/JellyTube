package com.kintmin.presentation.component.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** [secretNames] 가 null 이면 비밀로 만드는 스위치를 두지 않는다. 비밀모드가 꺼져 있을 때다. */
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
        // 스위치만 사라지면 숨기려던 제목이 드러난 플레이리스트로 만들어진다.
        if (isSecret && secretNames == null) {
            LaunchedEffect(Unit) { onDismiss() }
            return@JellyTubeDialog
        }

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
            if (secretNames != null) SecretSwitchRow(isSecret = isSecret, onChange = { isSecret = it })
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
private fun SecretSwitchRow(
    isSecret: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = isSecret, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = "비밀 플레이리스트로 만들기",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "비밀모드를 켠 동안에만 보입니다",
                style = MaterialTheme.typography.bodyMedium,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
        Switch(
            checked = isSecret,
            onCheckedChange = null,
            colors = JellyTubeSelectionControlDefaults.switchColors(),
        )
    }
}

@Preview
@Composable
private fun SecretSwitchRowPreview() {
    JellyTubeTheme {
        SecretSwitchRow(isSecret = true, onChange = {})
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
