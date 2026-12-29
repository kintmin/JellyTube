package com.kintmin.presentation.ui.data_migration_receive.view

import com.kintmin.domain.edition.rule.EditionFeatures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.device.requiresLocalNetworkPermission
import com.kintmin.presentation.port.local_network.MigrationSource
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceivePhase
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceiveIntent
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceiveUiState
import com.kintmin.presentation.component.core.StatusText

/** 연결 전 단계(탐색 → 기기 선택 → 코드 입력 → 연결)를 그린다. */
@Composable
fun DataMigrationConnectView(
    uiState: DataMigrationReceiveUiState,
    sendIntent: (DataMigrationReceiveIntent) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val phase = uiState.phase) {
                is DataMigrationReceivePhase.Blocked -> {
                    StatusText("아직 끝나지 않은 작업이 있습니다. 모두 끝난 뒤에 데이터를 옮길 수 있습니다.")
                    phase.runningTasks.forEach { (task, count) -> StatusText("${task.label} ${count}건") }
                    // 페어링 뒤 막혔으면 보내는 기기가 광고를 내린 뒤라 다시 찾으면 못 찾는다.
                    Button(onClick = { sendIntent(DataMigrationReceiveIntent.OnClickRetry) }) {
                        Text("다시 확인")
                    }
                }
                DataMigrationReceivePhase.Searching -> {
                    CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, modifier = Modifier.size(32.dp))
                    StatusText(uiState.source?.let { "${it.name}에 연결하는 중입니다." } ?: "보내는 기기를 찾는 중입니다.")
                }
                is DataMigrationReceivePhase.SelectSource -> {
                    StatusText("데이터를 보낼 기기를 골라 주세요.")
                    phase.sources.forEach { source ->
                        OutlinedButton(
                            colors = JellyTubeButtonColors.secondary(),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = source.isCompatible,
                            onClick = { sendIntent(DataMigrationReceiveIntent.OnSelectSource(source)) },
                        ) {
                            Text(if (source.isCompatible) source.name else "${source.name} (앱 업데이트 필요)")
                        }
                    }
                    Button(onClick = { sendIntent(DataMigrationReceiveIntent.OnClickSearch) }) {
                        Text("다시 찾기")
                    }
                }
                DataMigrationReceivePhase.NotFound -> {
                    StatusText(
                        "기기를 찾지 못했습니다. 보내는 기기에서 보내기 화면이 열려 있는지, 같은 Wi-Fi인지" +
                            if (requiresLocalNetworkPermission) {
                                ", 설정 → 개인정보 보호 → 로컬 네트워크에서 ${EditionFeatures.APP_NAME} 앱이 켜져 있는지 확인해 주세요."
                            } else {
                                " 확인해 주세요."
                            },
                    )
                    Button(onClick = { sendIntent(DataMigrationReceiveIntent.OnClickSearch) }) {
                        Text("다시 찾기")
                    }
                }
                is DataMigrationReceivePhase.CodeInput -> {
                    StatusText("${uiState.source?.name ?: "보내는 기기"} 화면에 보이는 6자리 코드를 입력해 주세요.")
                    OutlinedTextField(
                        value = uiState.code,
                        onValueChange = { sendIntent(DataMigrationReceiveIntent.OnChangeCode(it)) },
                        singleLine = true,
                        isError = phase.errorMessage != null,
                        supportingText = phase.errorMessage?.let { message -> { Text(message) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        // 기본 primary·error 는 이 파란 카드 위에서 3:1 에 못 미친다. 카드 위 글자 계열로 맞춘다.
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            unfocusedBorderColor = JellyTubeTheme.colors.contentMuted,
                            cursorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            errorBorderColor = JellyTubeTheme.colors.destructiveContent,
                            errorCursorColor = JellyTubeTheme.colors.destructiveContent,
                            errorSupportingTextColor = JellyTubeTheme.colors.destructiveContent,
                        ),
                    )
                    Button(
                        enabled = uiState.canConnect,
                        onClick = { sendIntent(DataMigrationReceiveIntent.OnClickConnect) },
                    ) {
                        Text("연결하고 가져오기")
                    }
                }
                DataMigrationReceivePhase.Pairing -> {
                    CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, modifier = Modifier.size(32.dp))
                    StatusText("연결하는 중입니다.")
                }
                else -> {
                    StatusText("같은 Wi-Fi의 보내는 기기를 찾습니다.")
                    Button(onClick = { sendIntent(DataMigrationReceiveIntent.OnClickSearch) }) {
                        Text("기기 찾기")
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun DataMigrationConnectViewCodeInputPreview() {
    JellyTubeTheme {
        DataMigrationConnectView(
            uiState = DataMigrationReceiveUiState(
                phase = DataMigrationReceivePhase.CodeInput(errorMessage = "코드가 맞지 않습니다."),
                source = MigrationSource(name = "Galaxy S24", isCompatible = true),
                code = "4829",
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun DataMigrationConnectViewSelectSourcePreview() {
    JellyTubeTheme {
        DataMigrationConnectView(
            uiState = DataMigrationReceiveUiState(
                phase = DataMigrationReceivePhase.SelectSource(
                    listOf(
                        MigrationSource(name = "Galaxy S24", isCompatible = true),
                        MigrationSource(name = "Pixel 9", isCompatible = false),
                    ),
                ),
            ),
            sendIntent = {},
        )
    }
}
