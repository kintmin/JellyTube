package com.kintmin.presentation.ui.music_making.project

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.ui.music_making.MelodyProjectsIntent
import com.kintmin.presentation.ui.music_making.MelodyProjectsUiState

@Composable
internal fun ProjectDialogs(uiState: MelodyProjectsUiState, sendIntent: (MelodyProjectsIntent) -> Unit) {
    MelodyNameDialog(
        initialName = uiState.nameDialog?.initialName,
        isNew = uiState.nameDialog?.projectId == null,
        onDismiss = { sendIntent(MelodyProjectsIntent.OnDismissNameDialog) },
        onConfirm = { sendIntent(MelodyProjectsIntent.OnConfirmName(it)) },
    )
    val songNotice = if (uiState.projectToDelete?.hasSong == true) "\n이미 저장한 곡은 그대로 남습니다." else ""
    JellyTubeConfirmDialog(
        showDialog = uiState.projectToDelete != null,
        title = "프로젝트 삭제",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "'${uiState.projectToDelete?.name.orEmpty()}' 프로젝트를 지웁니다.\n찍은 음표가 모두 사라지고 되돌릴 수 없습니다.$songNotice",
        confirmText = "삭제",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(MelodyProjectsIntent.OnConfirmDelete) },
        onDismiss = { sendIntent(MelodyProjectsIntent.OnDismissDeleteDialog) },
    )
}

@Preview
@Composable
private fun ProjectDialogsPreview() {
    val uiState = MelodyProjectsUiState.getMock()
    JellyTubeTheme {
        ProjectDialogs(uiState = uiState.copy(projectToDelete = uiState.projectList?.last()), sendIntent = {})
    }
}
