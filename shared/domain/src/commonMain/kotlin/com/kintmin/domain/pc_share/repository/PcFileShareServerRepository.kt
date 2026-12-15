package com.kintmin.domain.pc_share.repository

import com.kintmin.domain.pc_share.port.PcUploadHandler
import kotlinx.coroutines.flow.StateFlow

interface PcFileShareServerRepository {
    val isRunning: StateFlow<Boolean>

    fun start(handler: PcUploadHandler)

    fun stop()
}
