package com.kintmin.data.remote.server

import com.kintmin.domain.file_share.ReceiveKeepAlive

internal object PassThroughReceiveKeepAlive : ReceiveKeepAlive {
    override suspend fun <T> keepAlive(block: suspend () -> T): T = block()
}
