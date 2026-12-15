package com.kintmin.jellytube.adapter.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.kintmin.jellytube.worker.AnomalyDataCheckWorker
import com.kintmin.presentation.port.background_work.StartAnomalyDataCheck
import kotlinx.coroutines.flow.first

class StartAnomalyDataCheckImpl(
    private val appContext: Context,
) : StartAnomalyDataCheck {

    override suspend operator fun invoke(): Boolean {
        val workManager = WorkManager.getInstance(appContext)

        val isAlreadyRunning = workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).first()
            .any { !it.state.isFinished }
        if (isAlreadyRunning) return false

        val request = OneTimeWorkRequestBuilder<AnomalyDataCheckWorker>().build()
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        return true
    }

    companion object {
        const val WORK_NAME = "anomaly_data_check"
    }
}
