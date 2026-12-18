package com.kintmin.ios.adapter.in_process

import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.usecase.CreateLyricsVariantUseCase
import com.kintmin.ios.notification.IosLocalNotification
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.app_scope.WorkResultToasts
import com.kintmin.presentation.port.background_work.StartLyricsVariantCreation
import com.kintmin.presentation.port.background_work.RunningTask
import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 계산 작업이라 전송 경로와 무관하다. 앱 수명 스코프에서 돌고 끝나면 로컬 알림으로 알린다.
 */
internal class IosStartLyricsVariantCreation(
    private val createLyricsVariantUseCase: CreateLyricsVariantUseCase,
    private val appLog: AppLog,
    private val workResultToasts: WorkResultToasts,
    private val scope: CoroutineScope,
) : StartLyricsVariantCreation {

    override suspend fun invoke(
        audioMediaId: Int,
        lyricFileFullPath: String,
        variant: LyricsVariant,
    ) {
        val job = scope.launch {
            IosRunningTaskTracker.track(RunningTask.LYRICS_VARIANT) {
                createLyricsVariantUseCase(audioMediaId, lyricFileFullPath, variant, isUserEdit = true)
            }
                .onSuccess {
                    IosLocalNotification.show(WorkResultNotice.LyricsVariantCreation.Success(variant, audioMediaId), workResultToasts::show)
                }
                .onFailure { throwable ->
                    appLog.sendErrorLog(ErrorLog(LogTag.LYRICS, "가사 변형 만들기 실패", throwable))
                    IosLocalNotification.show(WorkResultNotice.LyricsVariantCreation.Failure(variant), workResultToasts::show)
                }
        }
        job.join()
    }
}
