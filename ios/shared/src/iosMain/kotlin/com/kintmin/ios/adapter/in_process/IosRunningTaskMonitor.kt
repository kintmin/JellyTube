package com.kintmin.ios.adapter.in_process

import com.kintmin.domain.audio_edit.usecase.FetchSavingAudioMediaIdsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchSavingMelodyProjectIdsFlowUseCase
import com.kintmin.presentation.port.local_network.FileShareServerController
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.port.background_work.RunningTask
import kotlinx.coroutines.flow.first

internal class IosRunningTaskMonitor(
    private val fetchSavingAudioMediaIdsFlowUseCase: FetchSavingAudioMediaIdsFlowUseCase,
    private val fetchSavingMelodyProjectIdsFlowUseCase: FetchSavingMelodyProjectIdsFlowUseCase,
    private val fileShareServerController: FileShareServerController,
) : RunningTaskMonitor {

    override suspend fun runningTasks(): Map<RunningTask, Int> =
        (
            IosRunningTaskTracker.snapshot() +
                (RunningTask.AUDIO_EDIT_SAVE to fetchSavingAudioMediaIdsFlowUseCase().first().size) +
                (RunningTask.MELODY_SAVE to fetchSavingMelodyProjectIdsFlowUseCase().first().size) +
                (RunningTask.PC_FILE_SHARE to if (fileShareServerController.isRunning.value) 1 else 0)
            )
            .filterValues { it > 0 }
}
