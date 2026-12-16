package com.kintmin.data.file_share.server

import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.ServerSocket
import java.util.Collections
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class FileShareServerTest {

    @Test
    fun `포트를 다른 프로세스가 쥐고 있으면 시작 실패를 알리고 앱을 죽이지 않는다`() = runBlocking {
        val uncaught = Collections.synchronizedList(mutableListOf<Throwable>())
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> uncaught += e }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            ServerSocket(0).use { occupied ->
                val startFailed = CompletableDeferred<Unit>()
                val server = FileShareServer(scope, mockk(relaxed = true), port = occupied.localPort) {}

                server.launch(onStartFailed = { startFailed.complete(Unit) })

                withTimeout(5.seconds) { startFailed.await() }
                // 엔진 안의 예외가 처리되지 않으면 실패를 알린 뒤에 다른 스레드에서 터진다.
                delay(500.milliseconds)
                assertEquals(emptyList<Throwable>(), uncaught.toList())
            }
        } finally {
            scope.cancel()
            Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        }
    }
}
