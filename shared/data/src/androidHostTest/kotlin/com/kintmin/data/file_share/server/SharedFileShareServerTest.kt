package com.kintmin.data.file_share.server

import com.kintmin.data.file_share.server.advertisement.ServiceAdvertiser
import com.kintmin.data.file_share.server.migration.MigrationSessionHolder
import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import kotlin.io.path.createTempDirectory
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SharedFileShareServerTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val advertiser = RecordingAdvertiser()

    @After
    fun tearDown() {
        MigrationSessionHolder.close()
        scope.cancel()
    }

    @Test
    fun `포트를 다른 앱이 쥐어 PC 수신 서버가 뜨지 못하면 꺼짐이 되고 광고를 내린다`() = runBlocking {
        ServerSocket(0).use { occupied ->
            val server = sharedServer(occupied.localPort)

            server.startPcUpload(mockk(relaxed = true))

            withTimeout(5.seconds) { server.isPcUploadRunning.first { !it } }
            assertFalse(advertiser.isAdvertising)
        }
    }

    @Test
    fun `뜨지 못한 뒤 포트가 풀리고 다시 켜면 서버가 실제로 뜬다`() = runBlocking {
        val occupied = ServerSocket(0)
        val port = occupied.localPort
        val server = sharedServer(port)
        server.startPcUpload(mockk(relaxed = true))
        withTimeout(5.seconds) { server.isPcUploadRunning.first { !it } }
        occupied.close()

        server.startPcUpload(mockk(relaxed = true))

        withTimeout(5.seconds) { while (!canConnect(port)) delay(50.milliseconds) }
        assertTrue(server.isPcUploadRunning.value)
        assertTrue(advertiser.isAdvertising)
    }

    @Test
    fun `포트를 다른 앱이 쥐어 데이터 보내기 서버가 뜨지 못하면 세션을 닫고 광고를 내린다`() = runBlocking {
        ServerSocket(0).use { occupied ->
            val server = sharedServer(occupied.localPort)

            server.openMigrationSend(mockk(relaxed = true))

            val status = withTimeout(5.seconds) { server.migrationSendStatus.first { it !is DataMigrationSendStatus.WaitingForPair } }
            assertEquals(DataMigrationSendStatus.Idle, status)
            assertFalse(advertiser.isAdvertising)
        }
    }

    private fun sharedServer(port: Int) = SharedFileShareServer(
        scope = scope,
        appLog = mockk(relaxed = true),
        uploadTempDir = createTempDirectory().toString(),
        receiveKeepAlive = PassThroughReceiveKeepAlive,
        advertiser = advertiser,
        openDeviceAudio = { null },
        port = port,
    )

    private fun canConnect(port: Int): Boolean = runCatching { Socket("127.0.0.1", port).close() }.isSuccess

    private class RecordingAdvertiser : ServiceAdvertiser {
        @Volatile var isAdvertising = false

        override fun start(serviceTypes: Flow<Set<String>>) { isAdvertising = true }

        override fun stop() { isAdvertising = false }

        override fun refresh() = Unit
    }
}
