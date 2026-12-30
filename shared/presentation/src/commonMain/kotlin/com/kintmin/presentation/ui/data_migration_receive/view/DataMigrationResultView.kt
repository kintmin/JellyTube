package com.kintmin.presentation.ui.data_migration_receive.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.list.FailureItem
import com.kintmin.presentation.component.list.FailureListView
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.color.RESULT_DIVIDER_ALPHA
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceivePhase

/** 끝났거나 멈춘 뒤의 결과와 다음 행동. */
@Composable
fun DataMigrationResultView(
    phase: DataMigrationReceivePhase,
    onClickRetry: () -> Unit,
    onClickExit: () -> Unit,
) {
    val isFailure = phase is DataMigrationReceivePhase.Interrupted ||
        (phase is DataMigrationReceivePhase.Finished && phase.failures.isNotEmpty())
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isFailure) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (phase) {
                is DataMigrationReceivePhase.Interrupted -> {
                    Text("가져오기가 멈췄습니다", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(phase.message, style = MaterialTheme.typography.bodySmall)
                }
                is DataMigrationReceivePhase.Finished -> {
                    val title = if (phase.failures.isEmpty()) "모두 가져왔습니다" else "일부를 가져오지 못했습니다"
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (phase.newAudioMediaCount > 0 || phase.newPlaylistCount > 0 || phase.newMelodyProjectCount == 0) {
                        Text(
                            text = "새 음원 ${phase.newAudioMediaCount}곡과 새 플레이리스트 ${phase.newPlaylistCount}개를 들여왔습니다.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (phase.newMelodyProjectCount > 0) {
                        Text(
                            text = "프로젝트 ${phase.newMelodyProjectCount}개를 들여왔습니다. 음악 만들기 탭에서 이어서 고칠 수 있습니다.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (phase.failures.isNotEmpty()) {
                        Text(
                            text = "${phase.failures.size}개는 온전히 가져오지 못했습니다.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (phase.redownloadedCount > 0) {
                        Text(
                            text = "이 기기에서 재생할 수 없는 형식 ${phase.redownloadedCount}곡은 원본에서 다시 받았습니다.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (phase.secretPlaylistCount > 0) {
                        Text(
                            text = "비밀 플레이리스트 ${phase.secretPlaylistCount}개가 함께 들어왔습니다. " +
                                "설정 > 비밀모드를 켜면 볼 수 있습니다.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (phase.failures.isNotEmpty()) {
                        // 기본 구분선 색은 색이 깔린 카드 위에서 떠 보여 카드 글자색을 옅게 쓴다.
                        HorizontalDivider(color = LocalContentColor.current.copy(alpha = RESULT_DIVIDER_ALPHA))
                        FailureListView(phase.failures)
                    }
                }
                else -> Unit
            }
            if (isFailure) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClickExit, colors = JellyTubeButtonColors.secondary()) { Text("나가기") }
                    Button(onClick = onClickRetry) { Text("다시 시도") }
                }
            }
        }
    }
}

@Preview
@Composable
private fun DataMigrationResultViewFailuresPreview() {
    JellyTubeTheme {
        DataMigrationResultView(
            phase = DataMigrationReceivePhase.Finished(
                newAudioMediaCount = 27,
                newPlaylistCount = 2,
                redownloadedCount = 1,
                failures = listOf(
                    FailureItem("녹음 파일", "이 기기에서 재생할 수 없는 형식", isRetryable = false),
                    FailureItem("라이브 클립", "원본에서 다시 받을 수 없음", isRetryable = false),
                    FailureItem("커버곡", "전송 실패", isRetryable = true),
                ),
            ),
            onClickRetry = {},
            onClickExit = {},
        )
    }
}

@Preview
@Composable
private fun DataMigrationResultViewSuccessPreview() {
    JellyTubeTheme {
        DataMigrationResultView(
            phase = DataMigrationReceivePhase.Finished(30, 2, 0, emptyList(), secretPlaylistCount = 1, newMelodyProjectCount = 2),
            onClickRetry = {},
            onClickExit = {},
        )
    }
}
