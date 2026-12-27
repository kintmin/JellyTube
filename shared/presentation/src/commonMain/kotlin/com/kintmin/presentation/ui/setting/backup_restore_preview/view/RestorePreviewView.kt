package com.kintmin.presentation.ui.setting.backup_restore_preview.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.setting.backup_restore_preview.RestorePreviewItem
import com.kintmin.presentation.component.core.card.NoticeCard

@Composable
fun RestorePreviewView(preview: RestorePreviewItem) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${preview.createdAt} 백업", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                CountLine("백업에 있는 곡", "${preview.totalCount}곡")
                CountLine("이미 이 기기에 있음", "${preview.alreadyOnDeviceCount}곡")
                if (preview.redownloadCount > 0) {
                    CountLine("원본에서 다시 받음", "${preview.redownloadCount}곡")
                }
                if (preview.redownloadCount > 0 || preview.deviceAudioRedownloadableCount > 0) {
                    val prefix = if (preview.deviceAudioRedownloadableCount > 0) "최대 약" else "약"
                    CountLine("받을 용량", "$prefix ${preview.estimatedMegabytes} MB")
                }
                if (preview.deviceAudioCount > 0) {
                    CountLine("기기 파일에 다시 연결", "${preview.deviceAudioCount}곡")
                }
                if (preview.notRestorableCount > 0) {
                    CountLine("다시 받을 수 없음", "${preview.notRestorableCount}곡")
                }
                if (preview.answeredQuestionCount > 0) {
                    CountLine("뮤직랩에서 답한 문제", "${preview.answeredQuestionCount}개")
                }
                if (preview.melodyProjectCount > 0) {
                    CountLine("음악 만들기 프로젝트", "${preview.melodyProjectCount}개")
                }
            }
        }
        if (preview.redownloadCount == 0 && preview.deviceAudioCount == 0) {
            NoticeCard(
                icon = Icons.Rounded.Info,
                title = if (preview.totalCount == 0) "백업에 곡은 없습니다" else "백업의 곡이 이 기기에 모두 있습니다",
                text = "복원하면 빠진 플레이리스트 소속과 걸음수, 뮤직랩 기록, 음악 만들기 프로젝트만 맞춥니다.",
            )
        }
        if (preview.deviceAudioCount > 0) {
            NoticeCard(
                icon = Icons.Rounded.Info,
                title = "${preview.deviceAudioCount}곡은 이 기기의 파일에 다시 연결합니다",
                text = "같은 파일이 이 기기에 남아 있을 때만 이어집니다. 찾지 못하면 유튜브에서 받은 곡은 다시 받고, 나머지는 복원되지 않습니다.",
            )
        }
        if (preview.notRestorableCount > 0) {
            NoticeCard(
                icon = Icons.Rounded.Warning,
                title = "${preview.notRestorableCount}곡은 복원할 수 없습니다",
                text = "직접 가져온 파일처럼 원본이 유튜브 링크가 아닌 곡입니다.",
            )
        }
        NoticeCard(
            icon = Icons.Rounded.Info,
            title = "이미 있는 것은 그대로 둡니다",
            text = "같은 이름의 플레이리스트는 하나로 합칩니다. 편집한 음원과 직접 바꾼 플레이리스트 표지는 원본으로 돌아옵니다.",
        )
    }
}

@Composable
private fun CountLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun RestorePreviewViewPreview() {
    JellyTubeTheme {
        Surface {
            RestorePreviewView(preview = RestorePreviewItem("2026년 11월 20일 21시 4분", 452, 12, 431, 6, 2, 3, 1_650, 320, 4, false))
        }
    }
}
