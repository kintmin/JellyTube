package com.kintmin.presentation.ui.data_migration_receive.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistSelectorBottomSheet
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.designsystem.component.JellyTubeSelectionControlDefaults
import com.kintmin.presentation.component.core.card.NoticeCard
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.device_transfer.model.MigrationPreviewMelodyProjects
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationConfirmPlaylistItem
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceiveIntent
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceivePhase

/** 파일을 받기 전에 무엇이 들어오는지 보이고 받는 방식을 정한다. */
@Composable
fun DataMigrationConfirmView(
    phase: DataMigrationReceivePhase.Confirming,
    isSecretModeEnabled: Boolean,
    sendIntent: (DataMigrationReceiveIntent) -> Unit,
) {
    var isDestinationSheetVisible by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("이것을 받습니다", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (phase.showsAudioMediaCount) {
                    Text(
                        text = "새 음원 ${phase.newAudioMediaCount}곡과 플레이리스트 ${phase.playlists.size}개",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (phase.melodyProjects.newCount > 0) {
                    Text(
                        text = "새 음악 만들기 프로젝트 ${phase.melodyProjects.newCount}개",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (phase.receiveBytes > 0) {
                    Text(
                        text = "받을 용량은 약 ${phase.receiveMegabytes} MB 입니다.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (phase.showsAudioMediaCount) {
                    Text(
                        text = "이미 있는 곡은 이 기기의 정보를 그대로 둡니다.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (phase.melodyProjects.existingCount > 0) {
                    Text(
                        text = "프로젝트 ${phase.melodyProjects.existingCount}개는 이미 있어 이 기기의 것을 그대로 두고, 끊긴 음원만 잇습니다.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (phase.isStorageShort) {
            NoticeCard(
                icon = Icons.Rounded.Warning,
                title = "이 기기에 남은 공간이 모자랍니다",
                text = "받을 용량은 약 ${phase.receiveMegabytes} MB 인데 남은 공간은 ${phase.availableMegabytes} MB 입니다. " +
                    "받다가 공간이 다 차면 멈춥니다. 공간을 비운 뒤 받아 주세요.",
            )
        }

        if (phase.secretPlaylistCount > 0) {
            NoticeCard(
                icon = Icons.Rounded.Lock,
                title = "비밀 플레이리스트 ${phase.secretPlaylistCount}개가 함께 왔습니다",
                text = "보내는 기기에서 비밀모드를 켜고 보냈습니다. 함께 받으면 비밀 플레이리스트로 " +
                    "들어오고, 설정 > 비밀모드를 켤 때만 보입니다. 받지 않으면 비밀 플레이리스트는 " +
                    "빼고 나머지만 들어옵니다.",
            )
            ActionRow(
                title = "비밀 플레이리스트도 함께 받기",
                description = if (phase.acceptsSecret) {
                    "비밀 플레이리스트로 들어옵니다"
                } else {
                    "받지 않고 나머지만 받습니다"
                },
                onClick = {
                    sendIntent(DataMigrationReceiveIntent.OnToggleAcceptSecret(!phase.acceptsSecret))
                },
                trailing = {
                    Switch(
                        checked = phase.acceptsSecret,
                        onCheckedChange = {
                            sendIntent(DataMigrationReceiveIntent.OnToggleAcceptSecret(it))
                        },
                        colors = JellyTubeSelectionControlDefaults.switchColors(),
                    )
                },
            )
        }

        if (phase.conflictingPlaylists.isNotEmpty()) {
            MergeChoiceSection(
                conflictingPlaylists = phase.conflictingPlaylists,
                sendIntent = sendIntent,
            )
        }

        if (phase.destinationCandidates.isNotEmpty()) {
            ActionRow(
                title = "받은 곡을 담을 플레이리스트",
                description = phase.destinationCandidates.firstOrNull { it.isSelected }?.name ?: "미분류",
                onClick = { isDestinationSheetVisible = true },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { sendIntent(DataMigrationReceiveIntent.OnDeclineReceive) },
                colors = JellyTubeButtonColors.secondary(),
            ) {
                Text("받지 않기")
            }
            Button(onClick = { sendIntent(DataMigrationReceiveIntent.OnClickStartReceive) }) {
                Text("받기")
            }
        }
    }

    if (!isDestinationSheetVisible) return
    DownloadPlaylistSelectorBottomSheet(
        playlistList = phase.destinationCandidates,
        isSecretModeEnabled = isSecretModeEnabled && phase.allowsSecretDestination,
        onSelectPlaylist = { sendIntent(DataMigrationReceiveIntent.OnSelectDestinationPlaylist(it)) },
        onDismissRequest = { isDestinationSheetVisible = false },
        onCreatePlaylist = { title, type ->
            isDestinationSheetVisible = false
            sendIntent(DataMigrationReceiveIntent.OnCreateDestinationPlaylist(title, type))
        },
    )
}

@Composable
private fun MergeChoiceSection(
    conflictingPlaylists: List<DataMigrationConfirmPlaylistItem>,
    sendIntent: (DataMigrationReceiveIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "이름이 겹치는 플레이리스트 ${conflictingPlaylists.size}개",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "고르지 않은 것은 같은 이름으로 따로 만듭니다.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AccentTextButton(text = "전부 합치기", onClick = { sendIntent(DataMigrationReceiveIntent.OnClickMergeAll(true)) })
            AccentTextButton(text = "전부 따로 만들기", onClick = { sendIntent(DataMigrationReceiveIntent.OnClickMergeAll(false)) })
        }
        conflictingPlaylists.forEach { playlist ->
            DataMigrationConfirmPlaylistRowView(
                playlist = playlist,
                onClick = {
                    sendIntent(DataMigrationReceiveIntent.OnToggleMergePlaylist(playlist.sourceId))
                },
            )
        }
    }
}

@Preview
@Composable
private fun DataMigrationConfirmViewPreview() {
    JellyTubeTheme {
        DataMigrationConfirmView(
            phase = DataMigrationReceivePhase.Confirming(
                newAudioMediaCount = 12,
                playlists = listOf(
                    DataMigrationConfirmPlaylistItem(1, "운동할 때", 8, isSecret = false, isConflicting = true, isMerging = false),
                    DataMigrationConfirmPlaylistItem(2, "공유받은 즐겨찾기", 4, isSecret = false, isConflicting = false, isMerging = false),
                ),
                secretPlaylistCount = 1,
                destinationCandidates = listOf(DownloadPlaylistUiState(1, "미분류", isSelected = true, isSecret = false, isUncategorized = true)),
                receiveBytesWithoutSecret = 120_000_000,
                availableStorageBytes = 80_000_000,
                melodyProjectsWithoutSecret = MigrationPreviewMelodyProjects(newCount = 2, existingCount = 1),
            ),
            isSecretModeEnabled = false,
            sendIntent = {},
        )
    }
}
