package com.kintmin.data.file_share.server

import com.kintmin.fileshare.FileShareConstants
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import io.ktor.server.application.Application
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class FileShareServer(
    private val scope: CoroutineScope,
    private val appLog: AppLog,
    private val port: Int = FileShareConstants.DEFAULT_PORT,
    private val module: Application.() -> Unit,
) {
    private var serving: Job? = null

    /** 떠 있으면 내리고 다시 띄운다. [whileServing] 은 서버가 떠 있는 동안 돈다. */
    fun launch(onStartFailed: () -> Unit = {}, whileServing: suspend () -> Unit = {}) {
        val previous = serving
        serving = scope.launch {
            // 앞 서버가 포트를 놓기 전에 새로 띄우면 바인드에 실패한다.
            previous?.cancelAndJoin()
            serve(onStartFailed, whileServing)
        }
    }

    fun stop() {
        serving?.cancel()
        serving = null
    }

    private suspend fun serve(onStartFailed: () -> Unit, whileServing: suspend () -> Unit) {
        // 엔진은 바인드 실패 같은 예외를 자기 루트 코루틴에서 던진다. 받을 곳이 없으면 앱이 죽는다.
        val engineErrors = CoroutineExceptionHandler { _, e ->
            appLog.sendErrorLog(ErrorLog(LOG_TAG, "파일 공유 서버 엔진이 멈췄습니다", e))
        }
        val server = scope.embeddedServer(CIO, port = port, parentCoroutineContext = engineErrors) { module() }
        try {
            server.startSuspend(wait = false)
        } catch (e: Throwable) {
            // 바인드까지 끝낸 뒤 취소·실패하면 엔진이 포트를 쥔 채 남아 다음 시작이 실패한다.
            withContext(NonCancellable) { runCatching { server.stopSuspend(0, 0) } }
            // 엔진 자신의 실패도 CancellationException 으로 온다. 우리가 취소된 것인지는 예외가 아니라 이 코루틴으로 가른다.
            currentCoroutineContext().ensureActive()
            if (e !is CancellationException) appLog.sendErrorLog(ErrorLog(LOG_TAG, "파일 공유 서버를 띄우지 못했습니다", e))
            onStartFailed()
            return
        }
        try {
            whileServing()
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { server.stopSuspend(STOP_GRACE_MS, STOP_TIMEOUT_MS) }
        }
    }

    private companion object {
        const val LOG_TAG = "FileShareServer"
        const val STOP_GRACE_MS = 500L
        const val STOP_TIMEOUT_MS = 500L
    }
}
