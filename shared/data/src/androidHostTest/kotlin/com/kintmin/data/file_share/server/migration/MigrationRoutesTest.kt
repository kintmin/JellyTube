package com.kintmin.data.file_share.server.migration

import com.kintmin.data.file_share.server.PassThroughReceiveKeepAlive
import com.kintmin.data.file_share.server.fileShareApplication
import com.kintmin.domain.audio_media.usecase.ValidateUploadedAudioFileNameUseCase
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.port.MigrationSendHandler
import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository
import com.kintmin.domain.device_transfer.usecase.ExportMigrationDataUseCase
import com.kintmin.domain.device_transfer.usecase.OpenMigrationSendUseCase
import com.kintmin.domain.device_transfer.usecase.ResolveMigrationFilePathUseCase
import com.kintmin.domain.pc_file_share.usecase.CreatePcUploadHandlerUseCase
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.fileshare.MigrationFinishRequest
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.io.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MigrationRoutesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val exportUseCase = mockk<ExportMigrationDataUseCase>()
    private val resolvePathUseCase = mockk<ResolveMigrationFilePathUseCase>()

    private fun migrationSendHandler(): MigrationSendHandler {
        val handler = slot<MigrationSendHandler>()
        val repository = mockk<MigrationSendServerRepository> { every { open(capture(handler)) } just Runs }
        OpenMigrationSendUseCase(repository, exportUseCase, resolvePathUseCase, mockk(relaxed = true))(
            MigrationScope.Everything(includesSecret = false),
        )
        return handler.captured
    }
    private var session: MigrationSession? = MigrationSession(code = CODE, generateToken = { TOKEN })

    private val audioFile = MigrationFile(MigrationFileKind.AUDIO, "a.m4a")
    private val deviceAudioFile = MigrationFile(MigrationFileKind.AUDIO, "device.abc.Y29udGVudA.mp3")
    private var deviceAudioBytes: ByteArray? = byteArrayOf(4, 5)

    private fun serverTest(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        val audioPath = tempFolder.newFile("a.m4a").apply { writeBytes(byteArrayOf(1, 2, 3)) }.absolutePath
        coEvery { exportUseCase(any()) } returns Result.success(
            MigrationExport(
                snapshot = MigrationSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
                files = listOf(MigrationFileEntry(audioFile, size = 3), MigrationFileEntry(deviceAudioFile, size = 2)),
                downloadSettings = null,
            ),
        )
        coEvery { resolvePathUseCase(audioFile) } returns Result.success(audioPath)
        coEvery { resolvePathUseCase(deviceAudioFile) } returns Result.success(DEVICE_URI)
        coEvery { resolvePathUseCase(MigrationFile(MigrationFileKind.AUDIO, "secret.db")) } returns
            Result.success(tempFolder.newFile("secret.db").absolutePath)

        application {
            fileShareApplication(
                pcUploadHandler = CreatePcUploadHandlerUseCase(
                    importUploadedAudioMedia = mockk(),
                    validateUploadedAudioFileName = ValidateUploadedAudioFileNameUseCase(),
                    updateAudioMedia = mockk(),
                    replaceAudioMediaImage = mockk(),
                    playlistRepository = mockk { coEvery { getPlaylist(any()) } returns Result.failure(Exception()) },
                    audioTrackRepository = mockk { every { getSecretAudioMediaIdListFlow() } returns flowOf(emptyList()) },
                    appLog = mockk(relaxed = true),
                ).invoke {},
                appLog = mockk(relaxed = true),
                uploadTempDir = tempFolder.root.path,
                receiveKeepAlive = PassThroughReceiveKeepAlive,
                currentMigrationSession = { session },
                migrationSendHandler = migrationSendHandler(),
                openDeviceAudio = { uri ->
                    deviceAudioBytes?.takeIf { uri == DEVICE_URI }?.let { Buffer().apply { write(it) } }
                },
            )
        }
        block()
    }

    private suspend fun ApplicationTestBuilder.pair(code: String): HttpResponse =
        client.post(FileShareConstants.MIGRATION_PAIR_PATH) {
            contentType(ContentType.Application.Json)
            setBody("""{"code":"$code","deviceName":"iPhone"}""")
        }

    private suspend fun ApplicationTestBuilder.manifest(token: String?): HttpResponse =
        client.get(FileShareConstants.MIGRATION_MANIFEST_PATH) { token?.let { bearerAuth(it) } }

    private suspend fun ApplicationTestBuilder.file(kind: String, name: String, token: String?): HttpResponse =
        client.get("${FileShareConstants.MIGRATION_FILES_PATH}/$kind/$name") { token?.let { bearerAuth(it) } }

    @Test
    fun `이전 세션이 없으면 모든 경로가 404 다`() = serverTest {
        session = null

        assertEquals(HttpStatusCode.NotFound, pair(CODE).status)
        assertEquals(HttpStatusCode.NotFound, manifest(TOKEN).status)
        assertEquals(HttpStatusCode.NotFound, file("AUDIO", "a.m4a", TOKEN).status)
    }

    @Test
    fun `코드가 맞으면 토큰을 주고 틀리면 401 이다`() = serverTest {
        assertEquals(HttpStatusCode.Unauthorized, pair("000000").status)

        val response = pair(CODE)

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains(TOKEN))
    }

    @Test
    fun `이미 다른 기기가 페어링했으면 맞는 코드에만 409 이고 틀린 코드는 401 이다`() = serverTest {
        pair(CODE)

        assertEquals(HttpStatusCode.Conflict, pair(CODE).status)
        assertEquals(HttpStatusCode.Unauthorized, pair("000000").status)
    }

    @Test
    fun `토큰이 없거나 틀리면 manifest 와 파일이 401 이다`() = serverTest {
        pair(CODE)

        assertEquals(HttpStatusCode.Unauthorized, manifest(null).status)
        assertEquals(HttpStatusCode.Unauthorized, manifest("wrong").status)
        assertEquals(HttpStatusCode.Unauthorized, file("AUDIO", "a.m4a", "wrong").status)
    }

    @Test
    fun `manifest 를 받은 뒤 거기 있는 파일만 내려준다`() = serverTest {
        pair(CODE)
        assertEquals(HttpStatusCode.NotFound, file("AUDIO", "a.m4a", TOKEN).status)

        val manifest = manifest(TOKEN)
        assertEquals(HttpStatusCode.OK, manifest.status)
        assertTrue(manifest.bodyAsText().contains(""""formatVersion":${FileShareConstants.MIGRATION_FORMAT_VERSION}"""))

        val response = file("AUDIO", "a.m4a", TOKEN)
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(byteArrayOf(1, 2, 3).contentEquals(response.bodyAsBytes()))
        assertEquals(HttpStatusCode.NotFound, file("AUDIO", "secret.db", TOKEN).status)
        assertEquals(HttpStatusCode.NotFound, file("IMAGE", "a.m4a", TOKEN).status)
    }

    @Test
    fun `목록에는 있지만 디스크에서 사라진 파일은 410 으로 세션 없음과 구분한다`() = serverTest {
        pair(CODE)
        manifest(TOKEN)
        java.io.File(tempFolder.root, "a.m4a").delete()

        assertEquals(HttpStatusCode.Gone, file("AUDIO", "a.m4a", TOKEN).status)
    }

    @Test
    fun `기기 원본은 경로가 아니라 열어 준 스트림으로 내려준다`() = serverTest {
        pair(CODE)
        manifest(TOKEN)

        val response = file("AUDIO", deviceAudioFile.name, TOKEN)

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(byteArrayOf(4, 5).contentEquals(response.bodyAsBytes()))
    }

    @Test
    fun `기기 원본을 열지 못하면 410 이다`() = serverTest {
        pair(CODE)
        manifest(TOKEN)
        deviceAudioBytes = null

        assertEquals(HttpStatusCode.Gone, file("AUDIO", deviceAudioFile.name, TOKEN).status)
    }

    @Test
    fun `경로를 벗어나는 이름은 거부한다`() = serverTest {
        pair(CODE)
        manifest(TOKEN)

        assertEquals(HttpStatusCode.NotFound, file("AUDIO", "..%2F..%2Fa.m4a", TOKEN).status)
        assertEquals(HttpStatusCode.NotFound, file("AUDIO", "..%2Fsecret.db", TOKEN).status)
    }

    @Test
    fun `완료 알림은 토큰이 있어야 하고 세션에 결과를 남긴다`() = serverTest {
        var finished: MigrationFinishRequest? = null
        session = MigrationSession(code = CODE, generateToken = { TOKEN }, onFinished = { finished = it })
        pair(CODE)

        val unauthorized = client.post(FileShareConstants.MIGRATION_FINISH_PATH) {
            contentType(ContentType.Application.Json)
            setBody("""{"newAudioMediaCount":3,"failedCount":1}""")
        }
        val response = client.post(FileShareConstants.MIGRATION_FINISH_PATH) {
            bearerAuth(TOKEN)
            contentType(ContentType.Application.Json)
            setBody("""{"newAudioMediaCount":3,"failedCount":1}""")
        }

        assertEquals(HttpStatusCode.Unauthorized, unauthorized.status)
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(MigrationFinishRequest(newAudioMediaCount = 3, failedCount = 1), finished)
    }

    @Test
    fun `받지 않기 알림은 토큰이 있어야 하고 같은 코드로 다시 페어링하게 한다`() = serverTest {
        pair(CODE)

        val unauthorized = client.post(FileShareConstants.MIGRATION_DECLINE_PATH)
        val response = client.post(FileShareConstants.MIGRATION_DECLINE_PATH) { bearerAuth(TOKEN) }

        assertEquals(HttpStatusCode.Unauthorized, unauthorized.status)
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(HttpStatusCode.Unauthorized, manifest(TOKEN).status)
        assertEquals(HttpStatusCode.OK, pair(CODE).status)
    }

    private companion object {
        const val CODE = "123456"
        const val TOKEN = "issued-token"
        const val DEVICE_URI = "content://media/external/audio/media/1"
    }
}
