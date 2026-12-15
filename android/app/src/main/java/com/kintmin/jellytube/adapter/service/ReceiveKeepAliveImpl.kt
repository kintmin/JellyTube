package com.kintmin.jellytube.adapter.service

import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive

/** 서버가 켜져 있는 동안 포그라운드 서비스가 프로세스를 붙잡고 있으므로 따로 유예를 청하지 않는다. */
object ReceiveKeepAliveImpl : ReceiveKeepAlive {
    override suspend fun <T> keepAlive(block: suspend () -> T): T = block()
}
