package com.kintmin.jellytube.service.step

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
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.common.toBasicIsoString
import com.kintmin.domain.step_count.rule.DailyResetMark
import com.kintmin.domain.step_count.usecase.BackupStepSensorUseCase
import com.kintmin.domain.step_count.usecase.FetchIsStepEnabledFlowUseCase
import com.kintmin.domain.step_count.usecase.GetLastStepDataSinceUseCase
import com.kintmin.domain.step_count.usecase.GetStepCountUseCase
import com.kintmin.domain.step_count.usecase.ResetDataOncePerDayUseCase
import com.kintmin.domain.step_count.usecase.WriteSlotRowUseCase
import com.kintmin.jellytube.push_notification.PushNotificationIds
import com.kintmin.jellytube.push_notification.PushNotificationManager
import com.kintmin.jellytube.push_notification.notifications.SensorStepNotification
import com.kintmin.jellytube.receiver.DateChangeBroadcastReceiver
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.model.SentryEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * Known Issue:
 * - 자정에 Foreground가 안 켜져 있었다면, 당일 걸음수는 누락될 수 있음.
 * - 앱 업데이트가 끝나고 서비스가 다시 뜨기 전에 재부팅되면, 서비스가 마지막으로 기록한 뒤의 걸음수는 누락될 수 있음.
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
    private val getLastStepDataSinceUseCase: GetLastStepDataSinceUseCase by inject()
    private val writeSlotRowUseCase: WriteSlotRowUseCase by inject()
    private val appLog: AppLog by inject()

    private val foregroundServiceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private var stepSensorListener: SensorEventListener? = null

    private val currentStep = MutableStateFlow(0)
    private val currentStepSensor = MutableStateFlow<Long?>(null)

    private val stepSensorEvents = Channel<Long>(Channel.UNLIMITED)

    private val timeZoneFlow = MutableStateFlow(TimeZone.currentSystemDefault())

    private val stepSensorProcessor by lazy {
        StepSensorProcessor(
            getTimeZone = { timeZoneFlow.value },
            getLastStepDataSinceUseCase = getLastStepDataSinceUseCase,
            backupStepSensorUseCase = backupStepSensorUseCase,
            writeSlotRowUseCase = writeSlotRowUseCase,
        )
    }

    private val dateChangeBroadcastReceiver = DateChangeBroadcastReceiver().apply {
        setOnDateChangedListener(object : DateChangeBroadcastReceiver.OnDateChangedListener {
            override fun onDateChanged() {
                checkDailyReset()
            }

            override fun onTimeChanged() {
                // 사용자가 시간을 변경하거나, NTP 보정으로 인해 불리는 경우
                onClockChanged("TIME")
            }

            override fun onTimezoneChanged(timeZone: String) {
                val tz = runCatching { TimeZone.of(timeZone) }.getOrDefault(TimeZone.currentSystemDefault())
                timeZoneFlow.update { tz }
                onClockChanged("TIME_ZONE")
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

            currentStep.update { getStepCountUseCase(today()) }

            // getStepCountUseCase가 suspend되는 동안 자정이 지날 수 있음.
            // 날짜가 바뀐 경우 어제 걸음수를 오늘 걸음수로 사용하지 않도록 0으로 처리.
            checkDailyReset()

            registerStepSensor().onSuccess {
                registerStepResetReceiver()
                registerLightDarkModeSwitchListener()
                syncPushNotification()
                collectStepSensor()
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
        val stepSensor = checkNotNull(sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)) { "걸음수 센서가 없습니다." }

        val listener = StepCounterSensorListener(
            updateStep = { stepsSinceLastReboot -> updateStep(stepsSinceLastReboot) },
        )
        // 등록에 실패해도 예외 없이 false 만 돌려준다.
        check(sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)) {
            "registerListener=false sensor=${stepSensor.name} vendor=${stepSensor.vendor}"
        }
        stepSensorListener = listener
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
            }.sample(1.seconds).collect {
                updateForegroundNotification()
            }
        }
    }

    /** 첫 값으로 시작 고정행을 넣고, 이후 값은 slot행으로 남긴다. 한 코루틴이 차례로 처리해 쓰기 순서가 섞이지 않는다. */
    private fun collectStepSensor() {
        foregroundServiceScope.launch {
            startMeasure(stepSensorEvents.receive())
            for (stepSensor in stepSensorEvents) {
                onStepSensorChanged(stepSensor)
            }
        }
    }

    private suspend fun startMeasure(firstStepSensor: Long) {
        val nowMillis = System.currentTimeMillis()
        val bootMillis = nowMillis - SystemClock.elapsedRealtime()
        val started = stepSensorProcessor.start(firstStepSensor, nowMillis, bootMillis)
        currentStepSensor.update { firstStepSensor }
        // 시작 고정행이 들어간 뒤라 DB 만으로 부팅 뒤 걸음까지 센다.
        currentStep.update { getStepCountUseCase(today()) }
        appLog.sendSentryEvent(
            SentryEvent.StepMeasureStarted(
                stepSensor = firstStepSensor,
                bootMillis = bootMillis,
                todayLastRowMillis = started.todayLastRowMillis,
                insertedBootZero = started.insertedBootZero,
                timeZoneId = timeZoneFlow.value.id,
            )
        )
    }

    private suspend fun onStepSensorChanged(stepSensor: Long) {
        // 하루 초기화는 직전 센서 값으로 자정 행을 남기므로 값을 바꾸기 전에 본다.
        checkDailyReset()
        currentStepSensor.value?.let { prev -> currentStep.update { it + (stepSensor - prev).toInt() } }
        currentStepSensor.update { stepSensor }
        stepSensorProcessor.onStepSensorChanged(stepSensor, System.currentTimeMillis())
    }

    private fun onClockChanged(kind: String) {
        val stepSensor = currentStepSensor.value ?: return
        foregroundServiceScope.launch {
            stepSensorProcessor.onClockChanged(stepSensor, System.currentTimeMillis())
            appLog.sendSentryEvent(SentryEvent.StepClockChanged(kind, stepSensor, timeZoneFlow.value.id))
        }
    }

    private fun today(): String = Clock.System.now().toLocalDateTime(timeZoneFlow.value).date.toBasicIsoString()

    private fun updateForegroundNotification() {
        pushNotificationManager.sendNotification(
            SensorStepNotification(
                currentStep.value,
            )
        )
    }

    private fun updateStep(newStepSensor: Long) {
        stepSensorEvents.trySend(newStepSensor)
    }

    private fun checkDailyReset() {
        resetDataOncePerDayUseCase.invoke(dailyResetMark, currentStep.value, currentStepSensor.value, timeZoneFlow.value) {
            currentStep.update { 0 }
        }
    }
}
