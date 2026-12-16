package com.kintmin.data.file_share.server

import com.kintmin.data.file_share.server.advertisement.FileShareServerOwner
import com.kintmin.data.file_share.server.advertisement.ServiceAdvertiser
import com.kintmin.data.file_share.server.advertisement.advertisedServiceTypes
import com.kintmin.data.file_share.server.migration.MigrationSessionHolder
import com.kintmin.domain.audio_media.model.ImportedAudioMediaResult
import com.kintmin.domain.audio_media.model.UploadedAudioFile
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.port.MigrationSendHandler
import com.kintmin.domain.pc_file_share.port.PcUploadHandler
import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.log.AppLog
import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.aSocket
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.io.RawSource
import kotlin.time.Duration.Companion.seconds

/**
 * PC 수신과 데이터 보내기가 한 서버(한 포트)를 같이 쓴다. 둘 중 하나라도 켜져 있으면 서버가 떠 있다.
 */
internal class SharedFileShareServer(
    private val scope: CoroutineScope,
    appLog: AppLog,
    uploadTempDir: String,
    receiveKeepAlive: ReceiveKeepAlive,
    private val advertiser: ServiceAdvertiser,
    openDeviceAudio: (uri: String) -> RawSource?,
    private val port: Int = FileShareConstants.DEFAULT_PORT,
) {

    private val lock = SynchronizedObject()

    private val owners = MutableStateFlow<Set<FileShareServerOwner>>(emptySet())

    private val _isPcUploadRunning = MutableStateFlow(false)
    val isPcUploadRunning: StateFlow<Boolean> = _isPcUploadRunning.asStateFlow()

    val migrationSendStatus: StateFlow<DataMigrationSendStatus> = MigrationSessionHolder.state

    private var pcUploadHandler: PcUploadHandler? = null
    private var migrationSendHandler: MigrationSendHandler? = null
    private var serverGeneration = 0

    private val server = FileShareServer(scope, appLog, port) {
        fileShareApplication(
            pcUploadHandler = CurrentPcUploadHandler(),
            appLog = appLog,
            uploadTempDir = uploadTempDir,
            receiveKeepAlive = receiveKeepAlive,
            currentMigrationSession = { MigrationSessionHolder.session.value },
            migrationSendHandler = CurrentMigrationSendHandler(),
            openDeviceAudio = openDeviceAudio,
        )
    }

    fun startPcUpload(handler: PcUploadHandler) {
        synchronized(lock) {
            pcUploadHandler = handler
            updateOwners(owners.value + FileShareServerOwner.PC_FILE_SHARE)
        }
    }

    fun stopPcUpload() {
        synchronized(lock) {
            updateOwners(owners.value - FileShareServerOwner.PC_FILE_SHARE)
            pcUploadHandler = null
        }
    }

    fun openMigrationSend(handler: MigrationSendHandler) {
        synchronized(lock) {
            migrationSendHandler = handler
            MigrationSessionHolder.open()
            updateOwners(owners.value + FileShareServerOwner.DATA_MIGRATION)
        }
    }

    fun closeMigrationSend() {
        synchronized(lock) {
            MigrationSessionHolder.close()
            updateOwners(owners.value - FileShareServerOwner.DATA_MIGRATION)
            migrationSendHandler = null
        }
    }

    /**
     * 서스펜드된 동안 OS 가 리슨 소켓을 회수하거나 광고를 내릴 수 있다. 둘 다 오류 없이 조용히 사라지므로
     * 복귀할 때 서버가 살아 있는지 보고 광고를 다시 등록한다.
     */
    fun resumeAfterSuspension() {
        scope.launch {
            if (owners.value.isEmpty()) return@launch
            if (!isListening()) synchronized(lock) { launchServer() }
            advertiser.refresh()
        }
    }

    private suspend fun isListening(): Boolean = suspendRunCatching {
        SelectorManager(Dispatchers.IO).use { selector ->
            withTimeout(PROBE_TIMEOUT) {
                aSocket(selector).tcp().connect(LOOPBACK_HOST, port).close()
            }
        }
    }.isSuccess

    private fun updateOwners(next: Set<FileShareServerOwner>) {
        val previous = owners.value
        owners.value = next
        _isPcUploadRunning.value = FileShareServerOwner.PC_FILE_SHARE in next
        when {
            previous.isEmpty() && next.isNotEmpty() -> {
                launchServer()
                advertiser.start(combine(owners, MigrationSessionHolder.state, ::advertisedServiceTypes))
            }
            previous.isNotEmpty() && next.isEmpty() -> {
                advertiser.stop()
                server.stop()
            }
        }
    }

    // 남겨 두면 광고가 포트를 쥔 다른 앱으로 손님을 보내고, 다시 켜도 이미 켜진 것으로 보여 서버를 띄우지 않는다.
    private fun launchServer() {
        val generation = ++serverGeneration
        server.launch(onStopped = { onServerStopped(generation) })
    }

    private fun onServerStopped(generation: Int) {
        synchronized(lock) {
            // 내리는 사이 다시 켰으면 앞 서버의 알림이다.
            if (generation != serverGeneration || owners.value.isEmpty()) return
            MigrationSessionHolder.close()
            updateOwners(emptySet())
            pcUploadHandler = null
            migrationSendHandler = null
        }
    }

    // 한쪽만 켜져 있어도 서버에는 두 경로가 다 있다. 꺼진 쪽으로 온 요청은 처리하지 않는다.
    private inner class CurrentPcUploadHandler : PcUploadHandler {
        override fun validateFileName(rawFileName: String?) =
            pcUploadHandler?.validateFileName(rawFileName) ?: stopped(PC_FILE_SHARE_STOPPED)

        override suspend fun importUploadedAudios(uploads: List<UploadedAudioFile>): List<Result<ImportedAudioMediaResult>> =
            pcUploadHandler?.importUploadedAudios(uploads) ?: uploads.map { stopped(PC_FILE_SHARE_STOPPED) }

        override suspend fun applyArtist(audioMediaIds: List<Int>, artist: String) =
            pcUploadHandler?.applyArtist(audioMediaIds, artist) ?: stopped(PC_FILE_SHARE_STOPPED)

        override suspend fun applyThumbnail(audioMediaIds: List<Int>, imageData: ByteArray) =
            pcUploadHandler?.applyThumbnail(audioMediaIds, imageData) ?: stopped(PC_FILE_SHARE_STOPPED)
    }

    private inner class CurrentMigrationSendHandler : MigrationSendHandler {
        override suspend fun export(): Result<MigrationExport> = migrationSendHandler?.export() ?: stopped(MIGRATION_SEND_STOPPED)

        override suspend fun resolveFilePath(file: MigrationFile) = migrationSendHandler?.resolveFilePath(file) ?: stopped(MIGRATION_SEND_STOPPED)
    }

    private fun <T> stopped(message: String): Result<T> = Result.failure(IllegalStateException(message))
}

private val PROBE_TIMEOUT = 1.seconds
private const val LOOPBACK_HOST = "127.0.0.1"
private const val PC_FILE_SHARE_STOPPED = "PC 수신이 꺼져 있습니다."
private const val MIGRATION_SEND_STOPPED = "데이터 보내기가 꺼져 있습니다."
