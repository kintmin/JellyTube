package com.kintmin.data.file_share.server

import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive

internal object PassThroughReceiveKeepAlive : ReceiveKeepAlive {
    override suspend fun <T> keepAlive(block: suspend () -> T): T = block()
}
