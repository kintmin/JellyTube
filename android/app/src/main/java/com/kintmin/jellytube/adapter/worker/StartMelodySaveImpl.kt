package com.kintmin.jellytube.adapter.worker

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.kintmin.jellytube.worker.MelodySaveWorker
import com.kintmin.presentation.port.background_work.StartMelodySave

class StartMelodySaveImpl(
    private val appContext: Context,
) : StartMelodySave {

    override fun start(projectId: Int, newMediaName: String?): Result<Unit> = runCatching {
        val request = OneTimeWorkRequestBuilder<MelodySaveWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(MelodySaveWorker.inputDataOf(projectId, newMediaName))
            .build()
        WorkManager.getInstance(appContext).enqueue(request)
    }
}
