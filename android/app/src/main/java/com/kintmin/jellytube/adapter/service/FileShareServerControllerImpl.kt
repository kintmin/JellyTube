package com.kintmin.jellytube.adapter.service

import android.content.Context
import com.kintmin.domain.pc_file_share.usecase.FetchPcFileShareServerRunningUseCase
import com.kintmin.domain.pc_file_share.usecase.StartPcFileShareServerUseCase
import com.kintmin.domain.pc_file_share.usecase.StopPcFileShareServerUseCase
import com.kintmin.jellytube.push_notification.PushNotificationManager
import com.kintmin.jellytube.push_notification.notifications.DownloadResultNotification
import com.kintmin.jellytube.service.file_share.FileShareForegroundService
import com.kintmin.presentation.port.local_network.FileShareServerController
import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlinx.coroutines.flow.StateFlow

class FileShareServerControllerImpl(
    private val appContext: Context,
    private val startPcFileShareServer: StartPcFileShareServerUseCase,
    private val stopPcFileShareServer: StopPcFileShareServerUseCase,
    fetchPcFileShareServerRunning: FetchPcFileShareServerRunningUseCase,
    private val pushNotificationManager: PushNotificationManager,
) : FileShareServerController {

    override val isRunning: StateFlow<Boolean> = fetchPcFileShareServerRunning()

    override fun start() {
        startPcFileShareServer { result ->
            pushNotificationManager.sendNotification(
                DownloadResultNotification(
                    WorkResultNotice.Download.Success(
                        artist = result.audioMedia.artist,
                        name = result.audioMedia.name,
                        playlistId = result.playlistIdOnDownload,
                        audioMediaId = result.audioMedia.id,
                    ),
                ),
            )
        }
        FileShareForegroundService.startService(appContext, FileShareForegroundService.Owner.PC_FILE_SHARE)
            .onFailure { stopPcFileShareServer() }
    }

    override fun stop() {
        stopPcFileShareServer()
        FileShareForegroundService.stopService(appContext, FileShareForegroundService.Owner.PC_FILE_SHARE)
    }
}
