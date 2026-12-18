package com.kintmin.presentation.ui.main.youtube_search.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.youtube_search.PendingSecretRelease
import com.kintmin.presentation.ui.main.youtube_search.toPlaceText

/** [pending] 이 있으면 띄운다. */
@Composable
fun SecretReleaseOnDownloadDialog(
    pending: PendingSecretRelease?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val secretPlace = pending?.secretPlaylistNames?.toPlaceText()?.let { "비밀 플레이리스트 $it" } ?: "비밀 플레이리스트"
    JellyTubeConfirmDialog(
        showDialog = pending != null,
        title = "비밀에서 빼고 담기",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "'${pending?.audioMediaName.orEmpty()}' 음원은 이미 $secretPlace 에 있습니다." +
            "\n비밀에서 빼고 '${pending?.targetPlaylistName.orEmpty()}' 에 담으면 비밀 플레이리스트에서 빠지고 '전체' 에도 나타납니다.",
        confirmText = "빼고 담기",
        confirmStyle = ConfirmStyle.Removal,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
fun SecretReleaseOnDownloadDialogPreview() {
    JellyTubeTheme {
        SecretReleaseOnDownloadDialog(
            pending = PendingSecretRelease(
                url = "https://www.youtube.com/watch?v=a",
                playlistId = 3,
                audioMediaName = "밤편지",
                secretPlaylistNames = listOf("혼자 듣는 노래"),
                targetPlaylistName = "드라이브",
            ),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
