package com.kintmin.ios.adapter.in_process

import com.kintmin.domain.pc_file_share.usecase.FetchPcFileShareServerRunningUseCase
import com.kintmin.domain.pc_file_share.usecase.StartPcFileShareServerUseCase
import com.kintmin.domain.pc_file_share.usecase.StopPcFileShareServerUseCase
import com.kintmin.ios.notification.IosLocalNotification
import com.kintmin.presentation.port.local_network.FileShareServerController
import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlinx.coroutines.flow.StateFlow

internal class IosFileShareServerController(
    private val startPcFileShareServer: StartPcFileShareServerUseCase,
    private val stopPcFileShareServer: StopPcFileShareServerUseCase,
    fetchPcFileShareServerRunning: FetchPcFileShareServerRunningUseCase,
) : FileShareServerController {

    override val isRunning: StateFlow<Boolean> = fetchPcFileShareServerRunning()

    override fun start() = startPcFileShareServer { result ->
        IosLocalNotification.show(
            WorkResultNotice.Download.Success(
                artist = result.audioMedia.artist,
                name = result.audioMedia.name,
                playlistId = result.playlistIdOnDownload,
                audioMediaId = result.audioMedia.id,
            ),
        )
    }

    override fun stop() = stopPcFileShareServer()
}
