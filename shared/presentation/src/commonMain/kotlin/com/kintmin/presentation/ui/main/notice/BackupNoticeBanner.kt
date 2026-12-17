package com.kintmin.presentation.ui.main.notice

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/**
 * 백업 폴더가 없거나 접근할 수 없을 때 띄운다. 다이얼로그가 아닌 것은 이것이 오류가 아니라 **상태**여서다 —
 * 막을 일이 아니라 알릴 일이고, 첫 화면에 모달을 둘 겹치지 않게 한다.
 */
@Composable
fun BackupNoticeBanner(
    isFolderUnavailable: Boolean,
    onClickChooseFolder: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NoticeBannerCard(
        modifier = modifier,
        icon = Icons.Rounded.Backup,
        title = if (isFolderUnavailable) "백업 폴더에 접근할 수 없습니다" else "백업할 폴더를 정해 두세요",
        message = if (isFolderUnavailable) {
            "폴더를 다시 지정해야 하루 한 번 백업이 이어집니다."
        } else {
            "음원 파일은 빼고 목록만 하루 한 번 저장해 용량을 거의 차지하지 않습니다. 전에 쓰던 백업이 있으면 지금 되돌릴 수 있습니다."
        },
        dismissContentDescription = "백업 안내 닫기",
        onDismiss = onDismiss,
    ) {
        TextButton(colors = JellyTubeButtonColors.textOnSecondaryContainer(), onClick = onClickChooseFolder) {
            Text(if (isFolderUnavailable) "폴더 다시 정하러 가기" else "폴더 정하러 가기")
        }
    }
}

@Preview
@Composable
private fun BackupNoticeBannerPreview() {
    JellyTubeTheme {
        BackupNoticeBanner(isFolderUnavailable = false, onClickChooseFolder = {}, onDismiss = {})
    }
}

@Preview
@Composable
private fun BackupNoticeBannerFolderUnavailablePreview() {
    JellyTubeTheme {
        BackupNoticeBanner(isFolderUnavailable = true, onClickChooseFolder = {}, onDismiss = {})
    }
}
