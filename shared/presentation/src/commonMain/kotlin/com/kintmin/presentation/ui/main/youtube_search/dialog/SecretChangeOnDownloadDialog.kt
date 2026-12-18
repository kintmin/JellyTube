package com.kintmin.presentation.ui.main.youtube_search.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.youtube_search.PendingSecretChange
import com.kintmin.presentation.ui.main.youtube_search.toPlaceText

@Composable
fun SecretChangeOnDownloadDialog(
    pending: PendingSecretChange?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
    val name = pending?.audioMediaName.orEmpty()
    val target = pending?.targetPlaylistName.orEmpty()
    if (pending is PendingSecretChange.Move) {
        JellyTubeConfirmDialog(
            showDialog = true,
            title = "비밀 플레이리스트에 담기",
            message = "'$name' 음원을 '$target' 에 담으면 다른 플레이리스트에서 모두 빠지고 찜도 풀립니다." +
                "\n비밀에서 다시 빼도 원래 플레이리스트로 돌아가지 않습니다.",
            confirmText = "담기",
            confirmStyle = ConfirmStyle.Destructive,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
        return
    }
    val secretPlace = (pending as? PendingSecretChange.Release)?.secretPlaylistNames?.toPlaceText()
        ?.let { "비밀 플레이리스트 $it" } ?: "비밀 플레이리스트"
    JellyTubeConfirmDialog(
        showDialog = pending != null,
        title = "비밀에서 빼고 담기",
        message = "'$name' 음원은 이미 $secretPlace 에 있습니다." +
            "\n비밀에서 빼고 '$target' 에 담으면 비밀 플레이리스트에서 빠지고 '전체' 에도 나타납니다.",
        confirmText = "빼고 담기",
        confirmStyle = ConfirmStyle.Removal,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
fun SecretChangeOnDownloadDialogReleasePreview() {
    JellyTubeTheme {
        SecretChangeOnDownloadDialog(
            pending = PendingSecretChange.Release(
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

@Preview
@Composable
fun SecretChangeOnDownloadDialogMovePreview() {
    JellyTubeTheme {
        SecretChangeOnDownloadDialog(
            pending = PendingSecretChange.Move(
                url = "https://www.youtube.com/watch?v=a",
                playlistId = 5,
                audioMediaName = "밤편지",
                targetPlaylistName = "혼자 듣는 노래",
            ),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
