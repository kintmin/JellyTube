package com.kintmin.presentation.ui.data_migration_send.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.PairingCodeStyle
import com.kintmin.presentation.ui.data_migration_send.DataMigrationSendStep
import com.kintmin.presentation.ui.data_migration_send.DataMigrationSendIntent
import com.kintmin.presentation.component.core.StatusText

@Composable
fun DataMigrationSendStatusView(
    step: DataMigrationSendStep,
    sendIntent: (DataMigrationSendIntent) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (step) {
                DataMigrationSendStep.Starting -> {
                    CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, modifier = Modifier.size(32.dp))
                }
                // 화면이 따로 그린다.
                is DataMigrationSendStep.Blocked -> Unit
                is DataMigrationSendStep.WaitingForPair -> {
                    StatusText("연결 코드")
                    Text(
                        text = step.code,
                        style = PairingCodeStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    StatusText("받는 기기에 이 코드를 입력해 주세요.")
                }
                is DataMigrationSendStep.Sending -> {
                    CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, modifier = Modifier.size(32.dp))
                    StatusText("연결된 기기: ${step.peerName}")
                    StatusText(
                        "받는 기기가 받을 것을 고른 뒤 파일을 받습니다. 고르는 동안은 멈춘 것처럼 보입니다.",
                    )
                }
                is DataMigrationSendStep.Finished -> {
                    StatusText("받는 기기가 받기를 마쳤습니다.")
                    if (step.newAudioMediaCount > 0 || step.newMelodyProjectCount == 0) {
                        StatusText("새 음원 ${step.newAudioMediaCount}곡을 옮겼습니다.")
                    }
                    if (step.newMelodyProjectCount > 0) {
                        StatusText("음악 만들기 프로젝트 ${step.newMelodyProjectCount}개를 옮겼습니다.")
                    }
                    if (step.failedCount > 0) {
                        StatusText(
                            "온전히 옮기지 못한 것이 ${step.failedCount}개 있습니다. 받는 기기에서 다시 시도하려면 이 화면을 열어 두세요.",
                        )
                    }
                }
                DataMigrationSendStep.Locked -> {
                    StatusText("코드를 여러 번 잘못 입력해 연결을 막았습니다.")
                    RenewCodeButton(sendIntent)
                }
                DataMigrationSendStep.Disconnected -> {
                    StatusText("보내기 연결이 끊겼습니다. 새 코드를 받아 받는 기기에서 다시 연결해 주세요.")
                    RenewCodeButton(sendIntent)
                }
            }
        }
    }
}

@Composable
private fun RenewCodeButton(sendIntent: (DataMigrationSendIntent) -> Unit) {
    Button(onClick = { sendIntent(DataMigrationSendIntent.OnClickRenewCode) }) {
        Text("새 코드 받기")
    }
}

@Preview
@Composable
private fun DataMigrationSendStatusViewWaitingPreview() {
    JellyTubeTheme {
        DataMigrationSendStatusView(step = DataMigrationSendStep.WaitingForPair("482913"), sendIntent = {})
    }
}

@Preview
@Composable
private fun DataMigrationSendStatusViewSendingPreview() {
    JellyTubeTheme {
        DataMigrationSendStatusView(step = DataMigrationSendStep.Sending("iPhone"), sendIntent = {})
    }
}

@Preview
@Composable
private fun DataMigrationSendStatusViewDisconnectedPreview() {
    JellyTubeTheme {
        DataMigrationSendStatusView(step = DataMigrationSendStep.Disconnected, sendIntent = {})
    }
}

@Preview
@Composable
private fun DataMigrationSendStatusViewFinishedPreview() {
    JellyTubeTheme {
        DataMigrationSendStatusView(step = DataMigrationSendStep.Finished(120, 3), sendIntent = {})
    }
}
