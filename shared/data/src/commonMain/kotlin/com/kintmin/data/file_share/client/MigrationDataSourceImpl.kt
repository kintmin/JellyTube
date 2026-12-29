package com.kintmin.data.file_share.client

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.fileshare.MigrationFinishRequest
import com.kintmin.fileshare.MigrationManifestDto
import com.kintmin.fileshare.MigrationPairRequest
import com.kintmin.fileshare.MigrationPairResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.URLProtocol
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.utils.io.readAvailable

internal class MigrationDataSourceImpl(
    private val client: HttpClient,
    private val localDeviceName: suspend () -> String,
) : MigrationDataSource {

    override suspend fun pair(host: String, port: Int, code: String): Result<String> = suspendRunCatching {
        client.post {
            migrationUrl(host, port, FileShareConstants.MIGRATION_PAIR_PATH)
            contentType(ContentType.Application.Json)
            setBody(MigrationPairRequest(code = code, deviceName = localDeviceName()))
            expectSuccess = true
        }.body<MigrationPairResponse>().token
    }

    override suspend fun fetchManifest(host: String, port: Int, token: String): Result<MigrationManifestDto> =
        suspendRunCatching {
            client.get {
                migrationUrl(host, port, FileShareConstants.MIGRATION_MANIFEST_PATH)
                bearerAuth(token)
                expectSuccess = true
                // 보내는 쪽이 파일 크기를 재고 프로젝트에 얹은 기기 음원을 끝까지 읽는 동안 한 바이트도 오지 않는다.
                timeout {
                    requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                    socketTimeoutMillis = MANIFEST_SOCKET_TIMEOUT_MILLIS
                }
            }.body()
        }

    override suspend fun finish(
        host: String,
        port: Int,
        token: String,
        newAudioMediaCount: Int,
        failedCount: Int,
        newMelodyProjectCount: Int,
    ): Result<Unit> = suspendRunCatching {
        client.post {
            migrationUrl(host, port, FileShareConstants.MIGRATION_FINISH_PATH)
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(MigrationFinishRequest(newAudioMediaCount, failedCount, newMelodyProjectCount))
            expectSuccess = true
        }
    }

    override suspend fun decline(host: String, port: Int, token: String): Result<Unit> = suspendRunCatching {
        client.post {
            migrationUrl(host, port, FileShareConstants.MIGRATION_DECLINE_PATH)
            bearerAuth(token)
            expectSuccess = true
        }
    }

    override suspend fun downloadFile(
        host: String,
        port: Int,
        token: String,
        kind: String,
        name: String,
        onChunk: (ByteArray, Int) -> Unit,
    ): Result<Unit> = suspendRunCatching {
        client.prepareGet {
            migrationUrl(host, port, FileShareConstants.MIGRATION_FILES_PATH)
            url.appendPathSegments(kind, name)
            bearerAuth(token)
            expectSuccess = true
            // 큰 파일은 공용 클라이언트의 요청 시간 상한을 넘긴다. 멈춤은 소켓 시간 상한이 잡는다.
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }.execute { response ->
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read == -1) break
                if (read > 0) onChunk(buffer, read)
            }
        }
    }

    private fun HttpRequestBuilder.migrationUrl(host: String, port: Int, path: String) {
        url {
            protocol = URLProtocol.HTTP
            this.host = host
            this.port = port
            encodedPath = path
        }
    }
}

private const val BUFFER_SIZE = 64 * 1024
private const val MANIFEST_SOCKET_TIMEOUT_MILLIS = 10 * 60_000L
