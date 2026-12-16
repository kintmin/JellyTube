package com.kintmin.presentation.ui.setting.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/**
 * 섹션 끝에 붙는 설명. 항목 줄과 헷갈리지 않게 제목 없이 한 단계 작은 글자로 쓰고,
 * 글은 아이콘 칸을 비워 항목 제목과 같은 선에서 시작한다.
 */
@Composable
fun SettingFooterView(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 항목 아이콘 칸과 너비를 맞춘다.
        Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = JellyTubeTheme.colors.contentMuted,
            )
        }
        Text(
            modifier = Modifier.weight(1f),
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun SettingFooterViewPreview() {
    JellyTubeTheme {
        SettingFooterView(text = "하루 한 번 곡 목록, 플레이리스트, 가사, 걸음수를 저장합니다. 음원 파일은 싣지 않습니다.")
    }
}
