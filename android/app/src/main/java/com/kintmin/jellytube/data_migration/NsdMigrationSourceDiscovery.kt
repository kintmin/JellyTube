package com.kintmin.jellytube.data_migration

import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.model.DebugLog
import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.kintmin.data.data_migration.isCompatibleMigrationFormat
import com.kintmin.domain.data_migration.model.MigrationEndpoint
import com.kintmin.fileshare.FileShareConstants
import com.kintmin.presentation.port.MigrationSourceDiscovery
import com.kintmin.presentation.port.model.MigrationSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.util.Collections
import kotlin.coroutines.resume

internal class NsdMigrationSourceDiscovery(
    context: Context,
    private val appLog: AppLog,
) : MigrationSourceDiscovery {

    private val manager = context.getSystemService(Context.NSD_SERVICE) as NsdManager

    /**
     * 찾을 때 푼 주소. 연결에 이것을 다시 써서 두 번 풀지 않는다 — 기기가 하나면 찾기가 끝난 그
     * 자리에서 연결로 이어지는데, 같은 이름을 곧바로 다시 풀면 앞의 풀기와 겹쳐 실패한다.
     */
    private var resolvedByName = emptyMap<String, NsdServiceInfo>()

    // TXT 는 주소를 풀어야 읽히는데 NSD 는 한 번에 하나만 푼다. 찾기가 끝난 뒤 차례로 푼다.
    override suspend fun discover(): List<MigrationSource> {
        val names = Collections.synchronizedSet(linkedSetOf<String>())
        val changes = Channel<Unit>(Channel.CONFLATED)
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                if (names.add(info.serviceName)) changes.trySend(Unit)
            }

            override fun onServiceLost(info: NsdServiceInfo) {
                if (names.remove(info.serviceName)) changes.trySend(Unit)
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                appLog.sendErrorLog(ErrorLog(LogTag.DEVICE_TRANSFER, "기기 탐색 시작 실패: errorCode=$errorCode"))
                changes.close()
            }

            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        runCatching {
            manager.discoverServices(FileShareConstants.MIGRATION_NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            appLog.sendErrorLog(ErrorLog(LogTag.DEVICE_TRANSFER, "기기 탐색 시작 실패", it))
            return emptyList()
        }
        try {
            withTimeoutOrNull(DISCOVERY_TIMEOUT_MILLIS) {
                if (changes.receiveCatching().isClosed) return@withTimeoutOrNull
                while (true) {
                    val next = withTimeoutOrNull(SETTLE_MILLIS) { changes.receiveCatching() } ?: break
                    if (next.isClosed) break
                }
            }
        } finally {
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        val resolved = linkedMapOf<String, NsdServiceInfo>()
        val sources = names.toList().distinct().sorted().map { name ->
            val info = resolveInfo(name, VERSION_RESOLVE_TIMEOUT_MILLIS)?.also { resolved[name] = it }
            MigrationSource(name = name, isCompatible = isCompatibleMigrationFormat(info?.formatVersion()))
        }
        resolvedByName = resolved
        return sources
    }

    override suspend fun resolve(source: MigrationSource): MigrationEndpoint? {
        resolvedByName[source.name]?.let { return it.toEndpoint() }
        // 시간이 다 돼 손을 뗀 풀기는 취소할 수단이 없어 프레임워크 안에 살아 있다. 그동안 부르면
        // 곧바로 실패하므로, 그 풀기가 끝날 틈을 주고 한 번 더 묻는다.
        val info = resolveInfo(source.name, RESOLVE_TIMEOUT_MILLIS)
            ?: run {
                delay(RESOLVE_RETRY_DELAY_MILLIS)
                resolveInfo(source.name, RESOLVE_TIMEOUT_MILLIS)
            }
        return info?.toEndpoint()
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveInfo(name: String, timeoutMillis: Long): NsdServiceInfo? = withTimeoutOrNull(timeoutMillis) {
        suspendCancellableCoroutine { continuation ->
            val target = NsdServiceInfo().apply {
                serviceName = name
                serviceType = FileShareConstants.MIGRATION_NSD_SERVICE_TYPE
            }
            manager.resolveService(
                target,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                        appLog.sendDebugLog(DebugLog(LogTag.DEVICE_TRANSFER, "기기 주소 풀기 실패: $name errorCode=$errorCode"))
                        if (continuation.isActive) continuation.resume(null)
                    }

                    override fun onServiceResolved(info: NsdServiceInfo) {
                        if (continuation.isActive) continuation.resume(info)
                    }
                },
            )
        }
    }
}

private fun NsdServiceInfo.formatVersion(): String? =
    attributes[FileShareConstants.MIGRATION_TXT_FORMAT_VERSION]?.decodeToString()

// Ktor 에 넘길 주소다. IPv6 는 범위 접미사(%wlan0)와 괄호 처리가 따라와 IPv4 로 고정한다.
@Suppress("DEPRECATION")
private fun NsdServiceInfo.toEndpoint(): MigrationEndpoint? {
    val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        hostAddresses.filterIsInstance<Inet4Address>().firstOrNull()
    } else {
        host as? Inet4Address
    }
    return address?.hostAddress?.let { MigrationEndpoint(host = it, port = port) }
}

// 마지막 변화 뒤 이만큼 조용하면 끝낸다. 짧으면 늦게 보인 두 번째 기기를 놓치고 첫 기기에 자동으로 붙는다.
private const val SETTLE_MILLIS = 3_000L
private const val DISCOVERY_TIMEOUT_MILLIS = 10_000L
private const val RESOLVE_TIMEOUT_MILLIS = 10_000L
private const val RESOLVE_RETRY_DELAY_MILLIS = 1_000L
// 버전을 못 읽어도 고르게 두므로 기다리지 않는다. 기기마다 차례로 풀어 목록이 늦게 뜨는 상한이다.
private const val VERSION_RESOLVE_TIMEOUT_MILLIS = 2_000L
