package com.kintmin.jellytube.adapter.service

import android.content.Context
import com.kintmin.jellytube.service.step.StepForegroundService
import com.kintmin.presentation.port.sensor.StepMeasurementController

class StepMeasurementControllerImpl(
    private val appContext: Context,
) : StepMeasurementController {

    override fun start() {
        StepForegroundService.startService(appContext)
    }

    override fun stop() {
        StepForegroundService.stopService(appContext)
    }
}
