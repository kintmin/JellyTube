package com.kintmin.ios.adapter.in_process

import com.kintmin.domain.melody_studio.usecase.SaveMelodyProjectUseCase
import com.kintmin.ios.notification.IosLocalNotification
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.app_scope.WorkResultToasts
import com.kintmin.presentation.platform.continueInBackgroundWhile
import com.kintmin.presentation.port.background_work.StartMelodySave
import com.kintmin.presentation.port.background_work.WorkResultNotice
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.completeMelodySave
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 앱 수명 스코프에서 소리를 만들므로 앱이 내려가면 유예 시간 뒤 멈춘다. */
internal class IosStartMelodySave(
    private val saveMelodyProjectUseCase: SaveMelodyProjectUseCase,
    private val playbackController: PlaybackController,
    private val appLog: AppLog,
    private val workResultToasts: WorkResultToasts,
    private val scope: CoroutineScope,
) : StartMelodySave {

    override fun start(projectId: Int, newMediaName: String?): Result<Unit> {
        scope.launch {
            // 이 스코프에는 예외 처리기가 없어 새는 예외는 앱을 죽인다
            val result = try {
                continueInBackgroundWhile { saveMelodyProjectUseCase(projectId, newMediaName) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(e)
            }
            val notice = result.fold(
                onSuccess = { playbackController.completeMelodySave(it, isReplaced = newMediaName == null) },
                onFailure = { throwable ->
                    appLog.sendErrorLog(ErrorLog(LogTag.MELODY_STUDIO, "프로젝트 저장 실패 id=$projectId", throwable))
                    WorkResultNotice.MelodySave.Failure
                },
            )
            IosLocalNotification.show(notice, workResultToasts::show)
        }
        return Result.success(Unit)
    }
}
