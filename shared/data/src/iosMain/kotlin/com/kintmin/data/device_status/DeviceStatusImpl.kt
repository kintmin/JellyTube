package com.kintmin.data.device_status

import com.kintmin.data.device_status.model.AppEnvironmentDto
import com.kintmin.data.device_status.model.ConnectionStatusDto
import com.kintmin.data.device_status.model.DeviceMemoryDto
import com.kintmin.data.device_status.model.ExternalDisplayDto
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSNumber
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSThread
import platform.Network.nw_interface_type_cellular
import platform.Network.nw_interface_type_wifi
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.Network.nw_path_uses_interface_type
import platform.darwin.dispatch_queue_create
import platform.darwin.sysctlbyname
import platform.UIKit.UIScreen
import platform.posix.size_tVar
import platform.posix.timeval
import platform.posix.uname
import platform.posix.utsname
import kotlin.concurrent.Volatile

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class DeviceStatusImpl : DeviceStatus {

    private val monitor = nw_path_monitor_create()
    private val queue = dispatch_queue_create("com.kintmin.data.device_status.NWPathMonitor", null)

    @Volatile
    private var cachedConnection: ConnectionStatusDto = ConnectionStatusDto(
        isConnected = false,
        isWifi = false,
        isCellular = false,
        downstreamKbps = 0,
        upstreamKbps = 0,
    )

    init {
        nw_path_monitor_set_queue(monitor, queue)
        nw_path_monitor_set_update_handler(monitor) { path ->
            path ?: return@nw_path_monitor_set_update_handler
            cachedConnection = ConnectionStatusDto(
                isConnected = nw_path_get_status(path) == nw_path_status_satisfied,
                isWifi = nw_path_uses_interface_type(path, nw_interface_type_wifi),
                isCellular = nw_path_uses_interface_type(path, nw_interface_type_cellular),
                downstreamKbps = 0,
                upstreamKbps = 0,
            )
        }
        nw_path_monitor_start(monitor)
    }

    // iOS는 앱에게 가용 RAM을 공식 API로 제공하지 않아, 관측용으로 총 물리 메모리를 기록한다.
    override fun getSystemMemory(): Result<DeviceMemoryDto> = runCatching {
        val totalMemory = NSProcessInfo.processInfo.physicalMemory.toLong()
        val attributes = NSFileManager.defaultManager.attributesOfFileSystemForPath(
            NSHomeDirectory(),
            null,
        )
        // 0 으로 떨어뜨리면 정말 공간이 없는 것과 구분되지 않아, 읽는 쪽이 공간 부족으로 알린다.
        val freeStorage = (attributes?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue
            ?: error("NSFileSystemFreeSize 를 읽지 못했습니다.")
        DeviceMemoryDto(
            availableRemMemory = totalMemory,
            isLowRemMemory = false,
            availableStorage = freeStorage,
        )
    }

    override fun getConnectionStatus(): Result<ConnectionStatusDto> = runCatching {
        cachedConnection
    }

    // UIDevice 는 메인 스레드에서만 읽으므로 스레드 제약이 없는 쪽으로 읽는다.
    override fun getAppEnvironment(): Result<AppEnvironmentDto> = runCatching {
        val bundle = NSBundle.mainBundle
        val versionName = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
        val buildNumber = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String
        val machine = memScoped {
            val systemInfo = alloc<utsname>()
            uname(systemInfo.ptr)
            systemInfo.machine.toKString()
        }
        AppEnvironmentDto(
            appVersion = "$versionName($buildNumber)",
            osVersion = "iOS ${NSProcessInfo.processInfo.operatingSystemVersionString}",
            deviceModel = machine,
        )
    }

    override fun getBootId(): Result<String> = runCatching {
        memScoped {
            val bootTime = alloc<timeval>()
            val size = alloc<size_tVar>().apply { value = sizeOf<timeval>().convert() }
            check(sysctlbyname("kern.boottime", bootTime.ptr, size.ptr, null, 0u) == 0) { "kern.boottime 을 읽지 못했습니다." }
            bootTime.tv_sec.toString()
        }
    }

    // 첫 화면은 기기 화면이다.
    override fun getExternalDisplays(): Result<List<ExternalDisplayDto>> = runCatching {
        check(NSThread.isMainThread) { "UIScreen 은 메인 스레드에서만 읽는다." }
        UIScreen.screens.drop(1).map { screen ->
            (screen as UIScreen).nativeBounds.useContents {
                ExternalDisplayDto(name = null, width = size.width.toInt(), height = size.height.toInt())
            }
        }
    }
}
