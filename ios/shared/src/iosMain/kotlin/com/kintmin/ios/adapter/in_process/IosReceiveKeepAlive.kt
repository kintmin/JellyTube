package com.kintmin.ios.adapter.in_process

import com.kintmin.domain.pc_share.port.ReceiveKeepAlive
import com.kintmin.presentation.platform.device.continueInBackgroundWhile

internal class IosReceiveKeepAlive : ReceiveKeepAlive {
    override suspend fun <T> keepAlive(block: suspend () -> T): T = continueInBackgroundWhile(block)
}
