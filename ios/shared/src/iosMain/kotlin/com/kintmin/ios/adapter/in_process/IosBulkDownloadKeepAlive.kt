package com.kintmin.ios.adapter.in_process

import com.kintmin.presentation.platform.device.continueInBackgroundWhile
import com.kintmin.presentation.port.background_work.BulkDownloadKeepAlive
import com.kintmin.presentation.port.background_work.BulkDownloadTask

internal class IosBulkDownloadKeepAlive : BulkDownloadKeepAlive {
    override suspend fun <T> keepAlive(task: BulkDownloadTask, block: suspend () -> T): T =
        IosRunningTaskTracker.track(task.runningTask) { continueInBackgroundWhile(block) }
}
