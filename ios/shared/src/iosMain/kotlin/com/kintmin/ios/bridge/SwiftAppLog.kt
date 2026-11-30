package com.kintmin.ios.bridge

import com.kintmin.data.python_bridge.ExtractorVersionLogGate
import com.kintmin.data.python_bridge.sendExtractorVersionLog
import com.kintmin.data.python_bridge.sendExtractorVersionReadFailedLog
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.model.SentryEvent
import com.kintmin.log.secret
import com.kintmin.presentation.playback_log.PlaybackLog
import org.koin.mp.KoinPlatform

/**
 * Swift 가 공유 앱 로그에 쓰는 자리.
 * 파일명이 Obj-C 클래스명을 정하므로 이 파일 이름을 바꾸면 Swift 호출부가 깨진다.
 *
 * Swift 가 `os_log` 로만 남기면 `Documents/app_logs` 에 가지 않는다. 로그 화면과 로그 공유가
 * 그 파일만 읽고, 기기에서 뽑아 볼 수 있는 것도 그 파일뿐이다.
 *
 * **태그를 받는 입구를 두지 않는다.** 태그는 Android 쪽 짝과 묶이는 결합 키라서 Swift 가
 * 문자열로 고를 수 있으면 조용히 어긋난다.
 */
fun swiftSecret(value: String, isSecret: Boolean): String = secret(value, isSecret)

fun swiftPlaybackLog(message: String) = debug(LogTag.PLAYBACK, message)

fun swiftPlaybackSongChangedLog(mediaId: String?, title: String, reason: String) {
    playbackLog()?.songChanged(mediaId, title, reason)
}

fun swiftPlaybackStateLog(isPlaying: Boolean, mediaId: String?, reason: String) {
    playbackLog()?.playStateChanged(isPlaying, mediaId, reason)
}

/** Swift 의 오류는 Kotlin 예외가 아니라 메시지로만 Issue 에 올라간다. */
fun swiftPlaybackFailedLog(message: String, detail: String, mediaId: String?) {
    playbackLog()?.failed(message, mediaId, detail = detail)
}

fun swiftDownloadLog(message: String) = debug(LogTag.DOWNLOAD, message)

fun swiftDownloadErrorLog(message: String) = error(LogTag.DOWNLOAD, message)

private val extractorVersionLogGate = ExtractorVersionLogGate()

/** 앱이 사는 동안 첫 호출만 true 다. Swift 는 true 를 받았을 때만 버전을 읽는다. */
fun swiftClaimExtractorVersionLog(): Boolean = extractorVersionLogGate.claim()

fun swiftExtractorVersionLog(version: String) {
    appLog()?.sendExtractorVersionLog(version)
}

fun swiftExtractorVersionReadFailedLog(reason: String) {
    appLog()?.sendExtractorVersionReadFailedLog(reason)
}

/** HLS fallback 건수를 세는 이벤트와 같은 내용의 디버그 로그를 함께 남긴다. */
fun swiftYoutubeDownloadFallbackLog(source: String, isSecret: Boolean, reason: String, formatId: String, transferProtocol: String) {
    val appLog = appLog() ?: return
    val loggedSource = secret(source, isSecret)
    appLog.sendSentryEvent(SentryEvent.YoutubeDownloadFallback(loggedSource, reason, formatId, transferProtocol))
    appLog.sendDebugLog(
        DebugLog(LogTag.DOWNLOAD, "HLS fallback: reason=$reason format=$formatId protocol=$transferProtocol source=$loggedSource"),
    )
}

fun swiftDeviceTransferLog(message: String) = debug(LogTag.DEVICE_TRANSFER, message)

fun swiftDeviceTransferErrorLog(message: String) = error(LogTag.DEVICE_TRANSFER, message)

// 로그 한 줄 때문에 앱이 죽어선 안 된다. Koin 이 서기 전에 불릴 수 있다.
private fun appLog(): AppLog? = runCatching { KoinPlatform.getKoin().get<AppLog>() }.getOrNull()

private fun playbackLog(): PlaybackLog? = runCatching { KoinPlatform.getKoin().get<PlaybackLog>() }.getOrNull()

private fun debug(tag: String, message: String) {
    appLog()?.sendDebugLog(DebugLog(tag, message))
}

private fun error(tag: String, message: String) {
    appLog()?.sendErrorLog(ErrorLog(tag, message))
}
