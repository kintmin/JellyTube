package com.kintmin.domain.file_share.repository

import com.kintmin.domain.file_share.PcUploadHandler
import kotlinx.coroutines.flow.StateFlow

interface PcFileShareServerRepository {
    val isRunning: StateFlow<Boolean>

    fun start(handler: PcUploadHandler)

    fun stop()
}
