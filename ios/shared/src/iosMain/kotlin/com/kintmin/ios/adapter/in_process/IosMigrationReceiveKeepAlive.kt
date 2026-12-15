package com.kintmin.ios.adapter.in_process

import com.kintmin.presentation.platform.device.continueInBackgroundWhile
import com.kintmin.presentation.port.background_work.MigrationReceiveKeepAlive

internal class IosMigrationReceiveKeepAlive : MigrationReceiveKeepAlive {
    override suspend fun <T> keepAlive(block: suspend () -> T): T = continueInBackgroundWhile(block)
}
