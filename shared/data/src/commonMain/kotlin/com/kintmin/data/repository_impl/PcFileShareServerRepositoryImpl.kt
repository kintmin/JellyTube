package com.kintmin.data.repository_impl

import com.kintmin.data.file_share.server.SharedFileShareServer
import com.kintmin.domain.pc_file_share.port.PcUploadHandler
import com.kintmin.domain.pc_file_share.repository.PcFileShareServerRepository
import kotlinx.coroutines.flow.StateFlow

/** [restrictHandler] 는 플랫폼이 받지 않을 업로드를 서버 단계에서 거르게 감싼다. */
internal class PcFileShareServerRepositoryImpl(
    private val server: SharedFileShareServer,
    private val restrictHandler: (PcUploadHandler) -> PcUploadHandler = { it },
) : PcFileShareServerRepository {

    override val isRunning: StateFlow<Boolean> = server.isPcUploadRunning

    override fun start(handler: PcUploadHandler) = server.startPcUpload(restrictHandler(handler))

    override fun stop() = server.stopPcUpload()
}
