package com.kintmin.jellytube.service.file_share

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.usecase.CloseMigrationSendUseCase
import com.kintmin.domain.device_transfer.usecase.FetchMigrationSendStatusUseCase
import com.kintmin.domain.pc_file_share.usecase.FetchPcFileShareServerRunningUseCase
import com.kintmin.domain.pc_file_share.usecase.StopPcFileShareServerUseCase
import com.kintmin.jellytube.intent.IntentRequestCode
import com.kintmin.jellytube.push_notification.PushNotificationGroupSummaryIds
import com.kintmin.jellytube.push_notification.PushNotificationIds
import com.kintmin.jellytube.push_notification.PushNotificationManager
import com.kintmin.jellytube.push_notification.notifications.BackupRestoreNotification
import com.kintmin.jellytube.push_notification.notifications.DataMigrationReceiveNotification
import com.kintmin.jellytube.push_notification.notifications.DataMigrationSendNotification
import com.kintmin.jellytube.push_notification.notifications.FileShareServerNotification
import com.kintmin.jellytube.push_notification.notifications.GroupSummaryNotification
import com.kintmin.jellytube.push_notification.notifications.PlaylistDownloadNotification
import com.kintmin.jellytube.push_notification.notifications.PushNotification
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Duration.Companion.milliseconds

class FileShareForegroundService : Service(), KoinComponent {

    private val fetchMigrationSendStatusUseCase: FetchMigrationSendStatusUseCase by inject()
    private val fetchPcFileShareServerRunningUseCase: FetchPcFileShareServerRunningUseCase by inject()
    private val stopPcFileShareServerUseCase: StopPcFileShareServerUseCase by inject()
    private val closeMigrationSendUseCase: CloseMigrationSendUseCase by inject()
    private val pushNotificationManager: PushNotificationManager by inject()
    private val appLog: AppLog by inject()

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isForeground = false
    private var migrationWakeLock: PowerManager.WakeLock? = null
    private var migrationWifiLock: WifiManager.WifiLock? = null
    private var migrationLockJob: Job? = null
    private var migrationWakeLockRenewJob: Job? = null
    private var generation = NO_GENERATION

    enum class Owner { PC_FILE_SHARE, DATA_MIGRATION, DATA_MIGRATION_RECEIVE, BACKUP_RESTORE, PLAYLIST_DOWNLOAD }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            if (Owner.DATA_MIGRATION !in owners.value) stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_REPOST_NOTIFICATION) {
            if (isForeground && Owner.DATA_MIGRATION in owners.value) startForegroundWith(DataMigrationSendNotification)
            return START_NOT_STICKY
        }
        intent?.getIntExtra(EXTRA_GENERATION, NO_GENERATION)?.takeIf { it != NO_GENERATION }?.let { generation = it }
        if (isForeground) return START_NOT_STICKY

        val notification = when {
            Owner.DATA_MIGRATION in owners.value -> DataMigrationSendNotification
            Owner.DATA_MIGRATION_RECEIVE in owners.value -> DataMigrationReceiveNotification
            Owner.BACKUP_RESTORE in owners.value -> BackupRestoreNotification
            Owner.PLAYLIST_DOWNLOAD in owners.value -> PlaylistDownloadNotification
            else -> FileShareServerNotification
        }
        runCatching { startForegroundWith(notification) }.onSuccess {
            isForeground = true
            holdLocksWhileMigrating()
            releaseOwnersWhoseServerStopped()
        }.onFailure {
            appLog.sendErrorLog(ErrorLog("FileShareForegroundService", "포그라운드 시작 실패", it))
            stopSelf()
            return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    private fun startForegroundWith(notification: PushNotification) {
        ServiceCompat.startForeground(
            this,
            notification.id,
            notification.createNotification(this),
            @SuppressLint("InlinedApi") ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        pushNotificationManager.sendNotification(
            GroupSummaryNotification(PushNotificationGroupSummaryIds.FILE_SHARE, notification.channel),
        )
    }

    override fun onDestroy() {
        // 알림의 중지나 OS 가 서비스를 내린 경우다. 서버도 함께 내린다.
        if (clearOwnersIfCurrent(generation)) {
            stopPcFileShareServerUseCase()
            closeMigrationSendUseCase()
        }
        releaseMigrationLocks()
        serviceScope.coroutineContext.cancelChildren()
        pushNotificationManager.cancelNotification(PushNotificationGroupSummaryIds.FILE_SHARE)
        super.onDestroy()
    }

    /**
     * 포그라운드 서비스는 프로세스를 살려 둘 뿐 CPU 와 Wi-Fi 를 깨워 두지 않는다. 화면이 꺼진 채 받는
     * 기기가 파일을 받아 가는 동안(또는 이 기기가 받는 동안) 멈추지 않도록 둘을 잡는다. 완료 뒤에도
     * 실패한 곡을 다시 받을 수 있어 세션이 닫힐 때까지 놓지 않는다.
     */
    /**
     * 서버가 스스로 멈추면(포트를 다른 앱이 쥐는 등) 그 기능은 끝났다. 알림이 남지 않게 owner 를 뺀다.
     * 서버가 owner 보다 먼저 멈출 수 있어 owner 가 바뀔 때도 본다. 켜고 끄는 쪽과 같은 메인 스레드에서
     * 지금 값으로 다시 보아야 막 다시 켠 owner 를 빼지 않는다.
     */
    private fun releaseOwnersWhoseServerStopped() {
        val pcRunning = fetchPcFileShareServerRunningUseCase()
        val migrationStatus = fetchMigrationSendStatusUseCase()
        serviceScope.launch(Dispatchers.Main) {
            combine(pcRunning, migrationStatus, owners) { _, _, _ -> }.collect {
                if (!pcRunning.value && Owner.PC_FILE_SHARE in owners.value) {
                    stopService(this@FileShareForegroundService, Owner.PC_FILE_SHARE)
                }
                if (migrationStatus.value == DataMigrationSendStatus.Idle && Owner.DATA_MIGRATION in owners.value) {
                    stopService(this@FileShareForegroundService, Owner.DATA_MIGRATION)
                }
            }
        }
    }

    private fun holdLocksWhileMigrating() {
        if (migrationLockJob?.isActive == true) return
        migrationLockJob = serviceScope.launch {
            combine(fetchMigrationSendStatusUseCase(), owners) { status, current ->
                status is DataMigrationSendStatus.Paired ||
                    status is DataMigrationSendStatus.Finished ||
                    Owner.DATA_MIGRATION_RECEIVE in current ||
                    Owner.BACKUP_RESTORE in current ||
                    Owner.PLAYLIST_DOWNLOAD in current
            }.distinctUntilChanged().collect { isHeld ->
                if (isHeld) acquireMigrationLocks() else releaseMigrationLocks()
            }
        }
    }

    @Synchronized
    private fun acquireMigrationLocks() {
        if (migrationWakeLock?.isHeld != true) {
            migrationWakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, MIGRATION_LOCK_TAG)
                // 다시 잡아도 개수가 쌓이지 않아야 release 한 번으로 놓인다.
                .apply { setReferenceCounted(false) }
                .apply { acquire(MIGRATION_LOCK_TIMEOUT_MS) }
            renewWakeLockBeforeTimeout()
        }
        if (migrationWifiLock?.isHeld != true) {
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            migrationWifiLock = (applicationContext.getSystemService(WIFI_SERVICE) as WifiManager)
                .createWifiLock(mode, MIGRATION_LOCK_TAG)
                .apply { acquire() }
        }
    }

    private fun renewWakeLockBeforeTimeout() {
        migrationWakeLockRenewJob?.cancel()
        migrationWakeLockRenewJob = serviceScope.launch {
            while (true) {
                delay(MIGRATION_LOCK_RENEW_MS.milliseconds)
                migrationWakeLock?.acquire(MIGRATION_LOCK_TIMEOUT_MS)
            }
        }
    }

    @Synchronized
    private fun releaseMigrationLocks() {
        migrationWakeLockRenewJob?.cancel()
        migrationWakeLockRenewJob = null
        migrationWakeLock?.takeIf { it.isHeld }?.release()
        migrationWakeLock = null
        migrationWifiLock?.takeIf { it.isHeld }?.release()
        migrationWifiLock = null
    }

    companion object {
        private const val ACTION_STOP = "com.kintmin.jellytube.FILE_SHARE_STOP"
        private const val ACTION_REPOST_NOTIFICATION = "com.kintmin.jellytube.FILE_SHARE_REPOST_NOTIFICATION"
        private const val EXTRA_GENERATION = "generation"
        private const val NO_GENERATION = -1

        private const val MIGRATION_LOCK_TAG = "JellyTube:migration"

        // 놓친 해제가 배터리를 끝까지 잡지 않도록 상한을 둔다.
        private const val MIGRATION_LOCK_TIMEOUT_MS = 2 * 60 * 60 * 1000L
        private const val MIGRATION_LOCK_RENEW_MS = MIGRATION_LOCK_TIMEOUT_MS - 10 * 60 * 1000L

        private val _owners = MutableStateFlow<Set<Owner>>(emptySet())
        val owners = _owners.asStateFlow()

        private var startedGeneration = NO_GENERATION

        @Synchronized
        private fun setOwners(owners: Set<Owner>) {
            _owners.value = owners
        }

        /** 나갔다 바로 다시 들어오면 앞 서비스의 onDestroy 가 새로 연 뒤에 온다. 마지막으로 띄운 서비스일 때만 비운다. */
        @Synchronized
        private fun clearOwnersIfCurrent(generation: Int): Boolean {
            if (generation != startedGeneration) return false
            setOwners(emptySet())
            return true
        }

        @Synchronized
        fun startService(context: Context, owner: Owner): Result<Unit> = runCatching {
            val previous = _owners.value
            setOwners(previous + owner)
            if (previous.isEmpty()) {
                try {
                    NotificationManagerCompat.from(context).cancel(PushNotificationIds.FILE_SHARE_SERVER)
                    startedGeneration++
                    context.startForegroundService(
                        Intent(context, FileShareForegroundService::class.java)
                            .putExtra(EXTRA_GENERATION, startedGeneration),
                    )
                } catch (e: Throwable) {
                    setOwners(previous)
                    throw e
                }
            }
        }

        @Synchronized
        fun stopService(context: Context, owner: Owner): Result<Unit> = runCatching {
            setOwners(_owners.value - owner)
            if (_owners.value.isEmpty()) {
                context.stopService(Intent(context, FileShareForegroundService::class.java))
            }
        }

        fun stopPendingIntent(context: Context): PendingIntent =
            actionPendingIntent(context, IntentRequestCode.FILE_SHARE_STOP_NOTIFICATION, ACTION_STOP)

        // Android 14 부터는 ongoing 이어도 사용자가 지울 수 있다. 지워지면 서비스가 다시 띄운다.
        fun repostNotificationPendingIntent(context: Context): PendingIntent =
            actionPendingIntent(context, IntentRequestCode.DATA_MIGRATION_SEND_NOTIFICATION_DELETED, ACTION_REPOST_NOTIFICATION)

        private fun actionPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent =
            PendingIntent.getService(
                context,
                requestCode,
                Intent(context, FileShareForegroundService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
