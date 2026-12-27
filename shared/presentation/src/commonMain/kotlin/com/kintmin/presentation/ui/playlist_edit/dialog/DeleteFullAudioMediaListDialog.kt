package com.kintmin.presentation.ui.playlist_edit.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.designsystem.theme.JellyTubeTheme

/**
 * 음원 파일 삭제 확인. [audioMediaName] 을 주면 단건으로, 주지 않으면 [selectedMediaCount] 건으로 묻는다.
 * [deviceCount] 는 기기 파일에 연결된 곡 수, [redownloadableCount] 는 유튜브에서 다시 받을 수 있는 곡 수다.
 * [melodyProjectCount] 는 멜로디 만들기로 만든 곡 수다. [isSecret] 이면 그 프로젝트도 함께 지워진다.
 */
@Composable
fun DeleteFullAudioMediaListDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    selectedMediaCount: Int,
    deleteAudioMediaList: () -> Unit,
    audioMediaName: String? = null,
    deviceCount: Int = 0,
    redownloadableCount: Int = selectedMediaCount,
    melodyProjectCount: Int = 0,
    isSecret: Boolean = false,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "음원 파일 삭제",
        message = deleteAudioMediaMessage(
            count = selectedMediaCount,
            deviceCount = deviceCount,
            redownloadableCount = redownloadableCount,
            audioMediaName = audioMediaName,
            melodyProjectCount = melodyProjectCount,
            isSecret = isSecret,
        ),
        confirmText = "삭제",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = deleteAudioMediaList,
        onDismiss = onDismiss,
    )
}

internal fun deleteAudioMediaMessage(
    count: Int,
    deviceCount: Int,
    redownloadableCount: Int,
    audioMediaName: String?,
    melodyProjectCount: Int = 0,
    isSecret: Boolean = false,
): String = buildString {
    val isAllDevice = deviceCount == count
    // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
    append(
        when {
            audioMediaName != null && isAllDevice -> "'$audioMediaName' 곡을 앱에서 지웁니다."
            audioMediaName != null -> "'$audioMediaName' 음원 파일을 지웁니다."
            isAllDevice -> "${count}곡을 앱에서 지웁니다."
            else -> "음원 파일 ${count}개를 지웁니다."
        },
    )
    append("\n모든 플레이리스트에서 사라집니다.")
    when {
        isAllDevice -> append("\n기기의 원본 파일은 남아 있어, 그 폴더를 다시 등록하면 돌아옵니다.")
        deviceCount > 0 -> append("\n기기에 연결된 ${deviceCount}곡은 원본 파일이 남아, 그 폴더를 다시 등록하면 돌아옵니다.")
    }
    val notRedownloadableCount = count - deviceCount - redownloadableCount
    when {
        isAllDevice -> Unit
        notRedownloadableCount == 0 -> append("\n다시 다운로드해야 재생할 수 있습니다.")
        audioMediaName != null -> append("\n유튜브에서 받은 곡이 아니라 다시 받을 수 없습니다.")
        else -> append("\n유튜브에서 받지 않은 ${notRedownloadableCount}곡은 다시 받을 수 없습니다.")
    }
    if (melodyProjectCount > 0) {
        append(
            if (isSecret) "\n멜로디 만들기로 만든 곡은 프로젝트도 함께 지웁니다."
            else "\n멜로디 만들기로 만든 곡은 프로젝트가 남아 가져오기 탭의 음악 만들기에 다시 나옵니다.",
        )
    }
}

@Preview
@Composable
fun DeleteFullAudioMediaListDialogPreview() {
    JellyTubeTheme {
        DeleteFullAudioMediaListDialog(
            isShow = true,
            onDismiss = {},
            selectedMediaCount = 4,
            deleteAudioMediaList = {},
        )
    }
}

@Preview
@Composable
fun DeleteSingleAudioMediaDialogPreview() {
    JellyTubeTheme {
        DeleteFullAudioMediaListDialog(
            isShow = true,
            onDismiss = {},
            selectedMediaCount = 1,
            deleteAudioMediaList = {},
            audioMediaName = "밤편지",
        )
    }
}

@Preview
@Composable
fun DeleteNotRedownloadableAudioMediaDialogPreview() {
    JellyTubeTheme {
        DeleteFullAudioMediaListDialog(
            isShow = true,
            onDismiss = {},
            selectedMediaCount = 1,
            deleteAudioMediaList = {},
            audioMediaName = "PC 에서 받은 녹음",
            redownloadableCount = 0,
        )
    }
}

@Preview
@Composable
fun DeleteDeviceAudioMediaDialogPreview() {
    JellyTubeTheme {
        DeleteFullAudioMediaListDialog(
            isShow = true,
            onDismiss = {},
            selectedMediaCount = 1,
            deleteAudioMediaList = {},
            audioMediaName = "밤편지",
            deviceCount = 1,
            redownloadableCount = 0,
        )
    }
}
