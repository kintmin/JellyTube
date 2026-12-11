package com.kintmin.jellytube.service

import android.Manifest.permission
import android.annotation.SuppressLint
import android.app.Service
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.kintmin.domain.app_setting.usecase.FetchIsStepEnabledFlowUseCase
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.extension.toBasicIsoString
import com.kintmin.domain.step.DailyResetMark
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.usecase.BackupStepSensorUseCase
import com.kintmin.domain.step.usecase.GetLastStepSensorForTodayUseCase
import com.kintmin.domain.step.usecase.GetStepCountUseCase
import com.kintmin.domain.step.usecase.ResetDataOncePerDayUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.jellytube.push_notification.PushNotificationIds
import com.kintmin.jellytube.push_notification.PushNotificationManager
import com.kintmin.jellytube.push_notification.notifications.SensorStepNotification
import com.kintmin.jellytube.receiver.DateChangeBroadcastReceiver
import com.kintmin.jellytube.service.step.ClearStepDataFromOtherDeviceUseCase
import com.kintmin.jellytube.service.step.FillLastStepSensorSavedAtUseCase
import com.kintmin.jellytube.service.step.UpdateLastStepSensorAtUseCase
import com.kintmin.jellytube.service.sensor.StepCounterSensorListener
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Instant

/**
 * Known Issue: 자정에 Foreground가 안 켜져 있었다면, 당일 걸음수는 누락될 수 있음.
 */
@OptIn(FlowPreview::class)
class StepForegroundService : Service(), KoinComponent {

    companion object {

        fun startService(context: Context): Result<Unit> {
            return runCatching {
                val hasActivityRecognition = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContextCompat.checkSelfPermission(context, permission.ACTIVITY_RECOGNITION) == PERMISSION_GRANTED
                } else {
                    true
                }

                if (!hasActivityRecognition) {
                    throw SecurityException("권한이 부족합니다. ACTIVITY_RECOGNITION: false")
                }

                val hasStepCounterSensor =
                    (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
                if (!hasStepCounterSensor) {
                    throw Exception("걸음수 센서가 없습니다.")
                }

                NotificationManagerCompat.from(context).cancel(PushNotificationIds.SENSOR_STEP)
                ContextCompat.startForegroundService(context, Intent(context, StepForegroundService::class.java))
            }
        }

        fun stopService(context: Context): Result<Unit> {
            return runCatching {
                context.stopService(Intent(context, StepForegroundService::class.java))
                NotificationManagerCompat.from(context).cancel(PushNotificationIds.SENSOR_STEP)
            }
        }
    }

    private val pushNotificationManager: PushNotificationManager by inject()
    private val resetDataOncePerDayUseCase: ResetDataOncePerDayUseCase by inject()
    private val dailyResetMark = DailyResetMark.today()
    private val backupStepSensorUseCase: BackupStepSensorUseCase by inject()
    private val fetchIsStepEnabledFlowUseCase: FetchIsStepEnabledFlowUseCase by inject()

    private val getStepCountUseCase: GetStepCountUseCase by inject()
    private val getLastStepSensorForTodayUseCase: GetLastStepSensorForTodayUseCase by inject()
    private val fillLastStepSensorSavedAtUseCase: FillLastStepSensorSavedAtUseCase by inject()
    private val clearStepDataFromOtherDeviceUseCase: ClearStepDataFromOtherDeviceUseCase by inject()
    private val updateLastStepSensorAtUseCase: UpdateLastStepSensorAtUseCase by inject()
    private val appLog: AppLog by inject()

    private val foregroundServiceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private var stepSensorListener: SensorEventListener? = null

    private val currentStep = MutableStateFlow(0)
    private val currentStepSensor = MutableStateFlow<Long?>(null)

    private var todayLastSavedStepSensorWhenStarted: LastStepSensor? = null
    private var bootId: String? = null

    private val timeZoneFlow = MutableStateFlow(TimeZone.currentSystemDefault())

    private val stepWriter = SequentialWriter(foregroundServiceScope) {
        appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 저장 실패", it))
    }

    private val stepSensorProcessor = StepSensorProcessor(
        getTimeZone = { timeZoneFlow.value },
        onBackupSensor = { sensor, saveMillis ->
            stepWriter.enqueue { backupStepSensorUseCase(sensor, saveMillis) }
        },
        onLastStepSensor = { sensor, savedAtMillis ->
            val timeZone = timeZoneFlow.value
            val currentBootId = bootId
            stepWriter.enqueue { updateLastStepSensorAtUseCase(sensor, savedAtMillis, currentBootId, timeZone) }
        },
        onDailyReset = { checkDailyReset() },
    )

    private val dateChangeBroadcastReceiver = DateChangeBroadcastReceiver().apply {
        setOnDateChangedListener(object : DateChangeBroadcastReceiver.OnDateChangedListener {
            override fun onDateChanged() {
                checkDailyReset()
            }

            override fun onTimeChanged() {
                // 사용자가 시간을 변경하거나, NTP 보정으로 인해 불리는 경우
                currentStepSensor.value?.let {
                    stepSensorProcessor.forceBackupWithCurrentTime(it, System.currentTimeMillis())
                }
            }

            override fun onTimezoneChanged(timeZone: String) {
                val tz = runCatching { TimeZone.of(timeZone) }.getOrDefault(TimeZone.currentSystemDefault())
                timeZoneFlow.update { tz }
                currentStepSensor.value?.let {
                    stepSensorProcessor.forceBackupWithCurrentTime(it, System.currentTimeMillis())
                }
            }
        })
    }

    private val lightDarkModeSwitchListener = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            updateForegroundNotification()
        }

        override fun onLowMemory() {}
    }

    override fun onBind(p0: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return if (startForegroundWithNotification()) START_STICKY else START_NOT_STICKY
    }

    override fun onCreate() {
        super.onCreate()

        // startForeground 전에 stopSelf 하면 OS 가 앱을 죽인다. 설정을 읽어 둔 상태면 아래 launch 가
        // onCreate 안에서 바로 stopSelf 까지 가므로, onStartCommand 를 기다리지 않고 여기서 먼저 올린다.
        if (!startForegroundWithNotification()) return

        foregroundServiceScope.launch {
            // 설정을 읽을 수 없으면 켜지 않는다. 끈 사용자에게 임의로 켜 주는 쪽이 더 나쁘다.
            val isStepEnabled = suspendRunCatching { fetchIsStepEnabledFlowUseCase().first() }
                .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 설정 읽기 실패", it)) }
                .getOrDefault(false)
            if (!isStepEnabled) {
                stopSelf()
                return@launch
            }

            // 앱마다·기기마다 다른 값이라 OS 기기 간 이전으로 따라온 데이터를 가린다.
            @SuppressLint("HardwareIds")
            val deviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
            if (deviceId != null && !clearStepDataFromOtherDeviceUseCase(deviceId)) {
                stopSelf()
                return@launch
            }

            val timeZone = timeZoneFlow.value
            val now = System.currentTimeMillis()
            val todayDate = Instant.fromEpochMilliseconds(now).toLocalDateTime(timeZone).date
            val today = todayDate.toBasicIsoString()
            todayLastSavedStepSensorWhenStarted = getLastStepSensorForTodayUseCase(today)
                ?.let { fillLastStepSensorSavedAtUseCase(today, todayDate.startOfDayMillis(timeZone), it, now - SystemClock.elapsedRealtime()) }
            // 커널 부팅마다 새로 정해지는 값이라 누적 센서가 0 으로 돌아가는 단위와 같다. 기기마다 달라 이전해 온 값과도 섞이지 않는다.
            bootId = withContext(Dispatchers.IO) { runCatching { File("/proc/sys/kernel/random/boot_id").readText().trim() }.getOrNull() }
            currentStep.update { getStepCountUseCase(today) }

            // getStepCountUseCase가 suspend되는 동안 자정이 지날 수 있음.
            // 날짜가 바뀐 경우 어제 걸음수를 오늘 걸음수로 사용하지 않도록 0으로 처리.
            checkDailyReset()

            registerStepSensor().onSuccess {
                registerStepResetReceiver()
                registerLightDarkModeSwitchListener()
                syncPushNotification()
            }.onFailure {
                appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 센서 등록 실패", it))
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        unregisterSensor()
        unregisterStepResetReceiver()
        unregisterLightDarkModeSwitchListener()
        foregroundServiceScope.coroutineContext.cancelChildren()

        super.onDestroy()
    }

    private fun startForegroundWithNotification(): Boolean = runCatching {
        val notificationData = SensorStepNotification(currentStep.value)
        ServiceCompat.startForeground(
            this,
            notificationData.id,
            notificationData.createNotification(this),
            @SuppressLint("InlinedApi") ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,
        )
    }.onFailure {
        appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "포그라운드 시작 실패", it))
        stopSelf()
    }.isSuccess

    private fun registerStepSensor(): Result<Unit> = runCatching {
        val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        stepSensorListener = StepCounterSensorListener(
            updateStep = { stepsSinceLastReboot -> updateStep(stepsSinceLastReboot) },
        )
        sensorManager.registerListener(stepSensorListener, stepSensor, SensorManager.SENSOR_DELAY_UI)
    }

    private fun unregisterSensor() {
        runCatching {
            val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
            stepSensorListener?.let { sensorManager.unregisterListener(it) }
            stepSensorListener = null
        }
    }

    private fun registerStepResetReceiver() {
        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            registerReceiver(dateChangeBroadcastReceiver, filter)
        }
    }

    private fun unregisterStepResetReceiver() {
        runCatching { unregisterReceiver(dateChangeBroadcastReceiver) }
    }

    private fun registerLightDarkModeSwitchListener() {
        runCatching { registerComponentCallbacks(lightDarkModeSwitchListener) }
    }

    private fun unregisterLightDarkModeSwitchListener() {
        runCatching { unregisterComponentCallbacks(lightDarkModeSwitchListener) }
    }

    private fun syncPushNotification() {
        foregroundServiceScope.launch {
            currentStep.onStart {
                updateForegroundNotification()
            }.sample(1000L).collect {
                updateForegroundNotification()
            }
        }
    }

    private fun updateForegroundNotification() {
        pushNotificationManager.sendNotification(
            SensorStepNotification(
                currentStep.value,
            )
        )
    }

    private fun updateStep(newStepSensor: Long) {
        val prevStepSensor = currentStepSensor.value
        val currentMillis = System.currentTimeMillis()
        val bootMillis = currentMillis - SystemClock.elapsedRealtime()
        stepSensorProcessor.updateStep(
            prevStepSensor = prevStepSensor,
            newStepSensor = newStepSensor,
            currentMillis = currentMillis,
            todayLastSaved = todayLastSavedStepSensorWhenStarted,
            bootMillis = bootMillis,
            bootId = bootId,
        ) { delta ->
            currentStep.update { it + delta }
        }
        currentStepSensor.update { newStepSensor }
    }

    private fun checkDailyReset() {
        resetDataOncePerDayUseCase.invoke(dailyResetMark, currentStep.value, currentStepSensor.value, timeZoneFlow.value) {
            currentStep.update { 0 }
            todayLastSavedStepSensorWhenStarted = null
        }
    }
}
