package com.kintmin.presentation.ui.setting.backup_restore_preview.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.list.FailureItem
import com.kintmin.presentation.component.list.FailureListView
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.setting.backup_restore_preview.RestorePhase

/** 끝났거나 멈춘 뒤의 결과. 다음 행동은 하단 바가 갖는다. */
@Composable
fun RestoreResultView(phase: RestorePhase) {
    val isFailure = phase is RestorePhase.Interrupted || (phase is RestorePhase.Finished && phase.failures.isNotEmpty())
    val titleColor = if (isFailure) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (phase) {
            is RestorePhase.Interrupted -> {
                Text("복원이 멈췄습니다", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = titleColor)
                Text(phase.message, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.contentMuted)
            }
            is RestorePhase.Finished -> {
                val title = if (phase.failures.isEmpty()) "모두 복원했습니다" else "일부 곡을 복원하지 못했습니다"
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = titleColor)
                Text(
                    text = "새 음원 ${phase.newAudioMediaCount}곡과 새 플레이리스트 ${phase.newPlaylistCount}개를 들여왔습니다.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (phase.answeredQuestionCount > 0) {
                    Text(
                        text = "뮤직랩에서 답한 문제 ${phase.answeredQuestionCount}개도 맞췄습니다.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (phase.melodyProjectCount > 0) {
                    Text(
                        text = "음악 만들기 프로젝트 ${phase.melodyProjectCount}개도 들여왔습니다.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (phase.failures.isNotEmpty()) {
                    HorizontalDivider()
                    FailureListView(phase.failures)
                    Text(
                        text = "같은 백업으로 다시 복원하면 실패한 곡만 다시 받습니다.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }
            }
            else -> Unit
        }
    }
}

@Preview
@Composable
private fun RestoreResultViewFailuresPreview() {
    JellyTubeTheme {
        Surface {
            RestoreResultView(
                phase = RestorePhase.Finished(
                    newAudioMediaCount = 420,
                    newPlaylistCount = 6,
                    answeredQuestionCount = 320,
                    melodyProjectCount = 4,
                    failures = listOf(
                        FailureItem("녹음 파일", "원본이 유튜브 링크가 아니라 다시 받을 수 없음", isRetryable = false),
                        FailureItem("비공개된 영상", "비공개 영상", isRetryable = false),
                    ),
                ),
            )
        }
    }
}

@Preview
@Composable
private fun RestoreResultViewInterruptedPreview() {
    JellyTubeTheme {
        Surface {
            RestoreResultView(
                phase = RestorePhase.Interrupted("복원이 멈췄습니다. 다시 시도하면 받아 둔 곡은 건너뛰고 빠진 곡만 받습니다."),
            )
        }
    }
}
