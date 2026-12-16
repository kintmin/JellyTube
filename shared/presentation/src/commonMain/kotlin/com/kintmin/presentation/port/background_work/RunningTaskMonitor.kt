package com.kintmin.presentation.port.background_work

import com.kintmin.presentation.port.background_work.RunningTask

interface RunningTaskMonitor {

    /** 진행 중인 작업만 개수와 함께 담는다. */
    suspend fun runningTasks(): Map<RunningTask, Int>
}
