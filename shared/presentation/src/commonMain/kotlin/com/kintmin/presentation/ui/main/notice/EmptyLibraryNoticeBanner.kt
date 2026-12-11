package com.kintmin.presentation.ui.main.notice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme

// 닫기가 없다 — 곡이 하나라도 들어오면 저절로 사라진다.
@Composable
fun EmptyLibraryNoticeBanner(
    onClick: () -> Unit,
    onClickRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .clickable(onClickLabel = "가져오기 탭으로 이동", role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "아직 담긴 곡이 없습니다", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "가져오기 탭에서 파일이나 PC, 다른 폰의 곡을 들일 수 있습니다.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
        // 곡이 없을 때는 백업 배너를 띄우지 않으므로, 다시 설치한 사람이 되돌릴 길은 여기가 잇는다.
        TextButton(
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
            onClick = onClickRestore,
        ) {
            Text(text = "전에 백업해 둔 곡 되돌리기")
        }
    }
}

@Preview
@Composable
private fun EmptyLibraryNoticeBannerPreview() {
    JellyTubeTheme {
        EmptyLibraryNoticeBanner(onClick = {}, onClickRestore = {})
    }
}
