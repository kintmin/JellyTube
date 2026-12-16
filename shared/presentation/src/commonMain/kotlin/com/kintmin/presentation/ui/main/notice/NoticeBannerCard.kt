package com.kintmin.presentation.ui.main.notice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

// 닫기 버튼 48dp 와 끝 여백 4dp. 글이 그 밑으로 들어가지 않게 비운다.
private val DismissButtonSpace = 52.dp

/** 첫 화면 목록 머리의 안내. 카드 자체는 누르지 않고, 할 일은 본문 아래 글자 버튼([actions])으로만 준다. */
@Composable
fun NoticeBannerCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    dismissContentDescription: String? = null,
    onDismiss: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Box {
            Row(
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = 14.dp,
                    end = if (dismissContentDescription == null) 16.dp else DismissButtonSpace,
                    bottom = 4.dp,
                ),
                verticalAlignment = Alignment.Top,
            ) {
                // 제목 한 줄 높이와 같은 크기라 위에 붙이면 제목 줄 가운데에 선다.
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(text = message, style = MaterialTheme.typography.bodySmall)
                    // 글자 버튼의 안쪽 여백만큼 당겨 버튼 글자가 본문 시작선에 선다.
                    Row(modifier = Modifier.offset(x = (-12).dp), content = actions)
                }
            }
            if (dismissContentDescription != null) {
                // 위 여백 없이 모서리에 붙여야 48dp 터치 영역 안의 X 가 제목 줄 높이에 선다.
                IconButton(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp),
                    onClick = onDismiss,
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = dismissContentDescription)
                }
            }
        }
    }
}

@Preview
@Composable
private fun NoticeBannerCardPreview() {
    JellyTubeTheme {
        NoticeBannerCard(
            icon = Icons.Rounded.Download,
            title = "아직 담긴 곡이 없습니다",
            message = "파일, PC, 다른 폰에서 곡을 가져오세요.",
        ) {
            TextButton(colors = JellyTubeButtonColors.textOnSecondaryContainer(), onClick = {}) { Text("곡 가져오기") }
            TextButton(colors = JellyTubeButtonColors.textOnSecondaryContainer(), onClick = {}) { Text("백업 되돌리기") }
        }
    }
}
