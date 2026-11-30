package com.kintmin.ios.adapter

import com.kintmin.domain.audio_media.usecase.DownloadAudioMediaUseCase
import com.kintmin.domain.lyrics.usecase.DownloadLyricsForAudioMediaUseCase
import com.kintmin.ios.download.IosDownloadTargetStore
import com.kintmin.ios.notification.IosLocalNotification
import com.kintmin.ios.task.IosRunningTaskTracker
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.presentation.platform.continueInBackgroundWhile
import com.kintmin.presentation.port.StartYoutubeDownload
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.addDownloadedMedia
import com.kintmin.presentation.port.model.RunningTask
import com.kintmin.presentation.port.model.WorkResultNotice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.time.DurationUnit

/**
 * 음원 바이트는 `URLSession` 이 받지만 추출·썸네일 받기·DB 기록은 앱이 해야 한다. 그래서
 * 작업 전체를 실행 유예로 감싼다 — 감싸지 않으면 홈으로 내리는 순간 멈춰서, 음원만 들어오고
 * 썸네일이 빠지거나 아예 시작도 못 한다.
 */
internal class IosStartYoutubeDownload(
    private val downloadAudioMediaUseCase: DownloadAudioMediaUseCase,
    private val downloadLyricsForAudioMediaUseCase: DownloadLyricsForAudioMediaUseCase,
    private val mediaControllerManager: PlaybackController,
    private val appLog: AppLog,
    private val downloadTargetStore: IosDownloadTargetStore,
) : StartYoutubeDownload {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun invoke(url: String, playlistId: Int) {
        downloadTargetStore.save(url, playlistId)
        scope.launch {
            IosRunningTaskTracker.track(RunningTask.YOUTUBE_DOWNLOAD) {
                continueInBackgroundWhile { downloadAudioMediaUseCase(url, playlistIdOnDownload = playlistId) }
            }
                .onSuccess { result ->
                    downloadTargetStore.remove(url)
                    // 가사는 실패해도 음원 등록을 되돌리지 않는다. 등록이 끝난 뒤라 고아가 생기지 않는다.
                    scope.launch {
                        continueInBackgroundWhile {
                            downloadLyricsForAudioMediaUseCase(
                                audioMediaId = result.audioMedia.id,
                                title = result.audioMedia.name,
                                targetDurationSeconds = result.audioMedia.audioDuration
                                    ?.toDouble(DurationUnit.SECONDS),
                            )
                        }
                    }

                    IosLocalNotification.show(
                        WorkResultNotice.Download.Success(
                            artist = result.audioMedia.artist,
                            name = result.audioMedia.name,
                            playlistId = result.playlistIdOnDownload,
                            audioMediaId = result.audioMedia.id,
                        ),
                    )

                    mediaControllerManager.addDownloadedMedia(result)
                }
                .onFailure { throwable ->
                    downloadTargetStore.remove(url)
                    appLog.sendDebugLog(
                        DebugLog(LogTag.DOWNLOAD, throwable.message.orEmpty()),
                    )
                    WorkResultNotice.Download.failureOf(throwable)?.let { IosLocalNotification.show(it) }
                }
        }
    }
}
