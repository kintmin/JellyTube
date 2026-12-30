package com.kintmin.presentation.ui.music_making.project

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import com.kintmin.presentation.component.core.dialog.JellyTubeDialogDefaults

@Composable
internal fun UnreadableProjectDialog(showDialog: Boolean, onDismiss: () -> Unit) {
    JellyTubeDialog(showDialog = showDialog, onDismiss = onDismiss) {
        DialogColumn(title = "프로젝트를 열 수 없습니다") {
            Text(
                text = "더 새로운 버전에서 만들었거나 내용이 손상되었습니다.\n앱을 최신 버전으로 업데이트한 뒤 다시 열어 보세요.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                modifier = Modifier.align(Alignment.End).padding(top = JellyTubeDialogDefaults.actionsSpacing),
                contentPadding = JellyTubeDialogDefaults.confirmButtonPadding,
                onClick = onDismiss,
            ) {
                Text(text = "확인", maxLines = 1)
            }
        }
    }
}

@Preview
@Composable
private fun UnreadableProjectDialogPreview() {
    JellyTubeTheme {
        UnreadableProjectDialog(showDialog = true, onDismiss = {})
    }
}
