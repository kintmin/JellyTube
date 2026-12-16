package com.kintmin.presentation.ui.playlist_download

import com.kintmin.presentation.port.background_work.RunningTask
import com.kintmin.presentation.ui.setting.data_migration_receive.DataMigrationFailureItem
import com.kintmin.presentation.ui.setting.data_migration_receive.DataMigrationStageItem
import com.kintmin.presentation.ui.setting.data_migration_receive.DataMigrationStageKind
import com.kintmin.presentation.ui.setting.data_migration_receive.DataMigrationStageStatus

data class PlaylistDownloadUiState(
    val phase: PlaylistDownloadPhase = PlaylistDownloadPhase.Reading,
    val stages: List<DataMigrationStageItem> = emptyList(),
    /** 받던 곡은 도중에 끊을 수 없어 그 곡이 끝날 때까지 멈추는 중이다. */
    val isStopping: Boolean = false,
) {
    val isRunning: Boolean get() = phase == PlaylistDownloadPhase.Running

    /** 재생목록에 담기 시작하면 끝까지 간다. */
    val canStop: Boolean
        get() = isRunning && !isStopping &&
            stages.none { it.kind == DataMigrationStageKind.APPLY && it.status == DataMigrationStageStatus.IN_PROGRESS }

    companion object {
        val STAGES = listOf(DataMigrationStageKind.REDOWNLOAD, DataMigrationStageKind.APPLY)

        fun stageLabel(kind: DataMigrationStageKind): String = when (kind) {
            DataMigrationStageKind.APPLY -> "재생목록에 담기"
            else -> "곡 받기"
        }

        fun getMock() = PlaylistDownloadUiState(
            phase = PlaylistDownloadPhase.Preview(PlaylistDownloadPreviewItem("드라이브할 때", 48, 5, 0, null, 41, 2, 160, false)),
        )

        fun getRunningMock() = PlaylistDownloadUiState(
            phase = PlaylistDownloadPhase.Running,
            stages = listOf(
                DataMigrationStageItem(DataMigrationStageKind.REDOWNLOAD, DataMigrationStageStatus.IN_PROGRESS, 17, 41),
                DataMigrationStageItem(DataMigrationStageKind.APPLY, DataMigrationStageStatus.PENDING),
            ),
        )
    }
}

sealed interface PlaylistDownloadPhase {
    data object Reading : PlaylistDownloadPhase
    data class ReadFailed(val message: String) : PlaylistDownloadPhase

    /** 받기 전에 끝나 있어야 하는 작업이 남아 있다. */
    data class Blocked(val runningTasks: Map<RunningTask, Int>) : PlaylistDownloadPhase

    /**
     * [askCellular] 면 Wi-Fi 가 아니라 계속할지 묻는다. [moveSecretOnDevice] 는 이미 있는 비밀 곡을
     * 옮길지이고, 고를 수 있을 때는 고르기 전까지 null 이라 받기를 시작하지 않는다.
     */
    data class Preview(
        val preview: PlaylistDownloadPreviewItem,
        val askCellular: Boolean = false,
        val moveSecretOnDevice: Boolean? = null,
    ) : PlaylistDownloadPhase {
        val canStart: Boolean
            get() = when {
                preview.canChooseSecretMove && moveSecretOnDevice == null -> false
                else -> preview.downloadCount + preview.alreadyOnDeviceCount > 0 || moveSecretOnDevice == true
            }
    }
    data object Running : PlaylistDownloadPhase

    /** 멈췄다. 받은 곡은 재생목록에 담겨 있어 다시 받으면 빠진 곡만 받는다. */
    data class Interrupted(val message: String) : PlaylistDownloadPhase
    data class Finished(
        val playlistId: Int?,
        val playlistName: String,
        val downloadedCount: Int,
        val alreadyOnDeviceCount: Int,
        val secretKeptCount: Int,
        val failures: List<DataMigrationFailureItem>,
        /** 비공개·삭제된 곡은 다시 받아도 받을 수 없어 세지 않는다. */
        val hasRetryableFailures: Boolean,
    ) : PlaylistDownloadPhase
}

data class PlaylistDownloadPreviewItem(
    val title: String,
    val totalCount: Int,
    val alreadyOnDeviceCount: Int,
    val secretOnDeviceCount: Int,
    /** 비밀모드가 꺼져 있으면 null 이라 제목을 보이지 않고 옮길지도 묻지 않는다. */
    val secretOnDeviceTitles: List<String>?,
    val downloadCount: Int,
    val unavailableCount: Int,
    val estimatedMegabytes: Long,
    val mergesIntoExistingPlaylist: Boolean,
) {
    val isLarge: Boolean get() = downloadCount > LARGE_DOWNLOAD_COUNT

    val canChooseSecretMove: Boolean get() = !secretOnDeviceTitles.isNullOrEmpty()

    private companion object {
        const val LARGE_DOWNLOAD_COUNT = 200
    }
}
