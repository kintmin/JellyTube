package com.kintmin.jellytube.adapter.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.kintmin.domain.step_count.port.ScheduleDailyStepClosing
import com.kintmin.jellytube.worker.DailyResetImmediatelyWorker

class ScheduleDailyStepClosingImpl(
    private val appContext: Context,
): ScheduleDailyStepClosing {

    override fun invoke(targetDate: String, lastDailyStep: Int, lastStepSensor: Long?) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<DailyResetImmediatelyWorker>()
                .setInputData(
                    workDataOf(
                        DailyResetImmediatelyWorker.KEY_TARGET_DATE to targetDate,
                        DailyResetImmediatelyWorker.KEY_LAST_STEPS to lastDailyStep,
                        DailyResetImmediatelyWorker.KEY_LAST_STEP_SENSOR to lastStepSensor,
                    )
                )
                .build()

            WorkManager.getInstance(appContext).enqueueUniqueWork(
                DailyResetImmediatelyWorker.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}