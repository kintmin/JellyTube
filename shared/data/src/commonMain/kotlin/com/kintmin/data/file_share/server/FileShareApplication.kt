package com.kintmin.data.file_share.server

import com.kintmin.data.file_share.server.migration.MigrationSession
import com.kintmin.data.file_share.server.migration.migrationRoutes
import com.kintmin.data.file_share.server.pc_upload.StagedUploads
import com.kintmin.data.file_share.server.pc_upload.pcUploadEndpoints
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.port.MigrationSendHandler
import com.kintmin.domain.pc_file_share.port.PcUploadHandler
import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive
import com.kintmin.fileshare.FileShareResponse
import com.kintmin.log.AppLog
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RouteSelector
import io.ktor.server.routing.RouteSelectorEvaluation
import io.ktor.server.routing.RoutingResolveContext
import io.ktor.server.routing.routing
import io.ktor.utils.io.discard
import kotlinx.io.RawSource
import kotlinx.serialization.json.Json

fun Application.installFileShareContentNegotiation() {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
}

/**
 * 본문을 읽지 않고 거절하면 서버가 연결을 닫는다. 아직 보내던 클라이언트는 응답 대신 끊김을 받아
 * 거절 사유를 보여 주지 못한다.
 */
suspend fun ApplicationCall.discardBody() {
    suspendRunCatching { receiveChannel().discard() }
}

internal fun Application.fileShareApplication(
    pcUploadHandler: PcUploadHandler,
    appLog: AppLog,
    uploadTempDir: String,
    receiveKeepAlive: ReceiveKeepAlive,
    currentMigrationSession: () -> MigrationSession?,
    migrationSendHandler: MigrationSendHandler,
    openDeviceAudio: (uri: String) -> RawSource?,
) {
    installFileShareContentNegotiation()
    val stagedUploads = StagedUploads()
    monitor.subscribe(ApplicationStopped) { stagedUploads.clear() }
    routing {
        migrationRoutes(currentMigrationSession, migrationSendHandler, openDeviceAudio)

        pcUploadRoutes(currentMigrationSession) {
            pcUploadEndpoints(
                handler = pcUploadHandler,
                appLog = appLog,
                uploadTempDir = uploadTempDir,
                receiveKeepAlive = receiveKeepAlive,
                stagedUploads = stagedUploads,
            )
        }
    }
}

/** 여기 묶은 PC 경로는 이전 세션이 열려 있는 동안 409 다. PC 가 바꾸는 경로는 모두 여기 둔다. */
private fun Route.pcUploadRoutes(currentMigrationSession: () -> MigrationSession?, build: Route.() -> Unit) {
    createChild(PcUploadRouteSelector).apply {
        install(RejectWhileMigrating) { this.currentMigrationSession = currentMigrationSession }
        build()
    }
}

private object PcUploadRouteSelector : RouteSelector() {
    override suspend fun evaluate(context: RoutingResolveContext, segmentIndex: Int): RouteSelectorEvaluation =
        RouteSelectorEvaluation.Transparent

    override fun toString(): String = "(pc upload)"
}

private class RejectWhileMigratingConfig {
    var currentMigrationSession: () -> MigrationSession? = { null }
}

private val RejectWhileMigrating = createRouteScopedPlugin("RejectWhileMigrating", ::RejectWhileMigratingConfig) {
    val currentMigrationSession = pluginConfig.currentMigrationSession
    onCall { call ->
        if (currentMigrationSession() == null) return@onCall
        call.discardBody()
        call.respond(HttpStatusCode.Conflict, FileShareResponse(success = false, message = "다른 기기와 데이터 이전 중입니다."))
    }
}
