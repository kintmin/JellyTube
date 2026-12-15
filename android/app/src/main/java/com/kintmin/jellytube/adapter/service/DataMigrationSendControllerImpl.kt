package com.kintmin.jellytube.adapter.service

import android.content.Context
import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.usecase.CloseMigrationSendUseCase
import com.kintmin.domain.device_transfer.usecase.FetchMigrationSendStatusUseCase
import com.kintmin.domain.device_transfer.usecase.OpenMigrationSendUseCase
import com.kintmin.jellytube.service.file_share.FileShareForegroundService
import com.kintmin.presentation.port.local_network.DataMigrationSendController
import kotlinx.coroutines.flow.StateFlow

/** PC 파일 수신과 같은 서버를 쓴다. 이전 엔드포인트는 세션이 열려 있을 때만 응답한다. */
class DataMigrationSendControllerImpl(
    private val appContext: Context,
    private val openMigrationSend: OpenMigrationSendUseCase,
    private val closeMigrationSend: CloseMigrationSendUseCase,
    fetchMigrationSendStatus: FetchMigrationSendStatusUseCase,
) : DataMigrationSendController {

    override val status: StateFlow<DataMigrationSendStatus> = fetchMigrationSendStatus()

    override fun start(scope: MigrationScope) {
        openMigrationSend(scope)
        FileShareForegroundService.startService(appContext, FileShareForegroundService.Owner.DATA_MIGRATION)
            .onFailure { closeMigrationSend() }
    }

    override fun stop() {
        closeMigrationSend()
        FileShareForegroundService.stopService(appContext, FileShareForegroundService.Owner.DATA_MIGRATION)
    }
}
