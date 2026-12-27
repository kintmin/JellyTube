package com.kintmin.jellytube.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.melody_studio.usecase.ReleaseMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.SaveMelodyProjectUseCase
import com.kintmin.jellytube.push_notification.PushNotificationIdGenerator
import com.kintmin.jellytube.push_notification.PushNotificationManager
import com.kintmin.jellytube.push_notification.notifications.MelodySaveNotification
import com.kintmin.jellytube.push_notification.notifications.MelodySaveResultNotification
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.port.background_work.WorkResultNotice
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.completeMelodySave
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MelodySaveWorker(
    private val appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams), KoinComponent {

    private val saveMelodyProjectUseCase: SaveMelodyProjectUseCase by inject()
    private val releaseMelodySaveUseCase: ReleaseMelodySaveUseCase by inject()
    private val playbackController: PlaybackController by inject()
    private val pushNotificationManager: PushNotificationManager by inject()
    private val appLog: AppLog by inject()

    private val progressNotificationId = PushNotificationIdGenerator.random()

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = MelodySaveNotification(id = progressNotificationId).createNotification(appContext)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(progressNotificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(progressNotificationId, notification)
        }
    }

    override suspend fun doWork(): Result {
        val projectId = inputData.getInt(INPUT_DATA_PROJECT_ID, -1)

        // 저장을 시작하면 예약은 저장하는 쪽이 푼다. 그 전에 끝나면 여기서 풀어야 한다.
        suspendRunCatching { setForegroundAsync(getForegroundInfo()) }.onFailure { error ->
            releaseMelodySaveUseCase(projectId)
            notifyFailure("포그라운드 서비스 시작 실패", error)
            return Result.failure()
        }

        val progressNotification = MelodySaveNotification(id = progressNotificationId)
        pushNotificationManager.sendNotification(progressNotification)

        val newMediaName = inputData.getString(INPUT_DATA_NEW_MEDIA_NAME)
        val result = saveMelodyProjectUseCase(projectId = projectId, newMediaName = newMediaName)
        pushNotificationManager.cancelNotification(progressNotification.id)

        return result.fold(
            onSuccess = { audioMedia ->
                val notice = withContext(Dispatchers.Main) {
                    playbackController.completeMelodySave(audioMedia = audioMedia, isReplaced = newMediaName == null)
                }
                pushNotificationManager.sendWorkResult(MelodySaveResultNotification(notice))
                Result.success()
            },
            onFailure = { error ->
                notifyFailure("프로젝트 저장 실패 id=$projectId", error)
                Result.failure()
            },
        )
    }

    private suspend fun notifyFailure(message: String, throwable: Throwable) {
        appLog.sendErrorLog(ErrorLog(LogTag.MELODY_STUDIO, message, throwable))
        pushNotificationManager.sendWorkResult(MelodySaveResultNotification(WorkResultNotice.MelodySave.Failure))
    }

    companion object {
        private const val INPUT_DATA_PROJECT_ID = "project_id"
        private const val INPUT_DATA_NEW_MEDIA_NAME = "new_media_name"

        /** [newMediaName] 이 없으면 원래 곡의 소리를 바꾼다. */
        fun inputDataOf(projectId: Int, newMediaName: String?): Data = workDataOf(
            INPUT_DATA_PROJECT_ID to projectId,
            INPUT_DATA_NEW_MEDIA_NAME to newMediaName,
        )
    }
}
