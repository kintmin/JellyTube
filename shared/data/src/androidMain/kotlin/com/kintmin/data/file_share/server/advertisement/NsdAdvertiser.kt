package com.kintmin.data.file_share.server.advertisement

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

internal class NsdAdvertiser(
    private val context: Context,
    private val scope: CoroutineScope,
    private val appLog: AppLog,
    private val resolveMigrationInstanceName: suspend () -> String,
) : ServiceAdvertiser {
    private val registrations = mutableMapOf<String, NsdManager.RegistrationListener>()
    private var migrationInstanceName = ""
    private var advertiseJob: Job? = null
    private var targets: Set<String> = emptySet()
    private var retryCount = 0
    private var isClosed = true

    @Synchronized
    override fun start(serviceTypes: Flow<Set<String>>) {
        if (advertiseJob?.isActive == true) return
        isClosed = false
        advertiseJob = scope.launch {
            val name = resolveMigrationInstanceName()
            synchronized(this@NsdAdvertiser) { migrationInstanceName = name }
            serviceTypes.distinctUntilChanged().collect(::sync)
        }
    }

    // 포그라운드 서비스가 서버와 함께 붙잡아 두므로 다시 등록할 일이 없다.
    override fun refresh() = Unit

    @Synchronized
    override fun stop() {
        advertiseJob?.cancel()
        advertiseJob = null
        isClosed = true
        sync(emptySet())
    }

    // 수집이 취소된 뒤에도 이미 꺼낸 값으로 한 번 더 불릴 수 있다. 닫힌 뒤에는 다시 등록하지 않는다.
    @Synchronized
    private fun sync(serviceTypes: Set<String>) {
        if (serviceTypes != targets) retryCount = 0
        targets = serviceTypes
        val manager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
        val wanted = if (isClosed) emptySet() else serviceTypes
        (registrations.keys - wanted).forEach { serviceType ->
            registrations.remove(serviceType)?.let { runCatching { manager.unregisterService(it) } }
        }
        (wanted - registrations.keys).forEach { serviceType ->
            val listener = object : NsdManager.RegistrationListener {
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) = onRegistrationFailed(serviceType, errorCode, this)
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceRegistered(info: NsdServiceInfo) {}
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
            }
            runCatching { manager.registerService(serviceInfo(serviceType), NsdManager.PROTOCOL_DNS_SD, listener) }
                .onSuccess { registrations[serviceType] = listener }
                .onFailure {
                    appLog.sendDebugLog(DebugLog(LogTag.SERVICE_ADVERTISE, "NSD 광고 등록 실패($serviceType, $retryCount): ${it.message ?: it::class.simpleName}"))
                    retry(serviceType, reason = "${it.message ?: it::class.simpleName}", cause = it)
                }
        }
    }

    // 실패한 등록을 남겨 두면 등록된 줄 알고 다시 시도하지 않아 받는 기기가 찾지 못한다.
    @Synchronized
    private fun onRegistrationFailed(serviceType: String, errorCode: Int, listener: NsdManager.RegistrationListener) {
        if (registrations[serviceType] !== listener) return
        registrations.remove(serviceType)
        appLog.sendDebugLog(DebugLog(LogTag.SERVICE_ADVERTISE, "NSD 광고 등록 실패($serviceType, $retryCount): errorCode=$errorCode"))
        // 콜백으로 온 실패는 예외가 없다. 유일한 단서인 errorCode 를 사유로 들고 간다.
        retry(serviceType, reason = "errorCode=$errorCode", cause = null)
    }

    // 광고 대상이 그대로면 다시 맞출 계기가 없다. 직접 다시 맞춘다.
    @Synchronized
    private fun retry(serviceType: String, reason: String, cause: Throwable?) {
        if (retryCount >= MAX_RETRIES) {
            appLog.sendErrorLog(ErrorLog(LogTag.SERVICE_ADVERTISE, "NSD 광고 등록을 $MAX_RETRIES 번 다시 시도했지만 실패: $serviceType ($reason)", cause))
            return
        }
        retryCount++
        scope.launch {
            delay(RETRY_DELAY)
            sync(targets)
        }
    }

    private fun serviceInfo(serviceType: String) = NsdServiceInfo().apply {
        val advertised = advertisedServiceOf(serviceType, migrationInstanceName)
        this.serviceType = serviceType
        port = FileShareConstants.DEFAULT_PORT
        serviceName = advertised.name
        advertised.txtRecord.forEach { (key, value) -> setAttribute(key, value) }
    }

    private companion object {
        const val MAX_RETRIES = 3
        val RETRY_DELAY = 2.seconds
    }
}
