package com.kintmin.ios.adapter.in_process

import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.usecase.CloseMigrationSendUseCase
import com.kintmin.domain.device_transfer.usecase.FetchMigrationSendStatusUseCase
import com.kintmin.domain.device_transfer.usecase.OpenMigrationSendUseCase
import com.kintmin.presentation.port.local_network.DataMigrationSendController
import kotlinx.coroutines.flow.StateFlow

/** PC 수신과 같은 서버를 쓴다. 화면을 켜 두는 일은 보내기 화면이 맡는다. */
internal class IosDataMigrationSendController(
    private val openMigrationSend: OpenMigrationSendUseCase,
    private val closeMigrationSend: CloseMigrationSendUseCase,
    fetchMigrationSendStatus: FetchMigrationSendStatusUseCase,
) : DataMigrationSendController {

    override val status: StateFlow<DataMigrationSendStatus> = fetchMigrationSendStatus()

    override fun start(scope: MigrationScope) = openMigrationSend(scope)

    override fun stop() = closeMigrationSend()
}
