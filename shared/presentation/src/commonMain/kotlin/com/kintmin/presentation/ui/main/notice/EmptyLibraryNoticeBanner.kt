package com.kintmin.presentation.ui.main.notice

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

// 닫기가 없다 — 곡이 하나라도 들어오면 저절로 사라진다.
@Composable
fun EmptyLibraryNoticeBanner(
    onClickImport: () -> Unit,
    onClickRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NoticeBannerCard(
        modifier = modifier,
        icon = Icons.Rounded.Download,
        title = "아직 담긴 곡이 없습니다",
        message = "파일, PC, 다른 폰에서 곡을 가져오세요.",
    ) {
        TextButton(colors = JellyTubeButtonColors.textOnSecondaryContainer(), onClick = onClickImport) {
            Text("곡 가져오기")
        }
        // 곡이 없을 때는 백업 배너를 띄우지 않으므로, 다시 설치한 사람이 되돌릴 길은 여기가 잇는다.
        TextButton(colors = JellyTubeButtonColors.textOnSecondaryContainer(), onClick = onClickRestore) {
            Text("백업 되돌리기")
        }
    }
}

@Preview
@Composable
private fun EmptyLibraryNoticeBannerPreview() {
    JellyTubeTheme {
        EmptyLibraryNoticeBanner(onClickImport = {}, onClickRestore = {})
    }
}
