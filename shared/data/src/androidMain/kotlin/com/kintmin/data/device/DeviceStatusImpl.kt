package com.kintmin.data.device

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import com.kintmin.data.device.model.AppEnvironmentDto
import com.kintmin.data.device.model.ConnectionStatusDto
import com.kintmin.data.device.model.DeviceMemoryDto
import com.kintmin.data.device.model.ExternalDisplayDto

class DeviceStatusImpl constructor(
    private val context: Context,
): DeviceStatus {

    override fun getSystemMemory(): Result<DeviceMemoryDto> {
        return runCatching {
            val memoryInfo = ActivityManager.MemoryInfo()
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            activityManager.getMemoryInfo(memoryInfo)
            val stat = StatFs(Environment.getDataDirectory().path)

            DeviceMemoryDto(
                availableRemMemory = memoryInfo.availMem,
                isLowRemMemory = memoryInfo.lowMemory,
                availableStorage = stat.availableBytes,
            )
        }
    }

    override fun getConnectionStatus(): Result<ConnectionStatusDto> {
        return runCatching {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            val isConnected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val isCellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            val downstreamKbps = capabilities?.linkDownstreamBandwidthKbps ?: 0
            val upstreamKbps = capabilities?.linkUpstreamBandwidthKbps ?: 0

            ConnectionStatusDto(
                isConnected = isConnected,
                isWifi = isWifi,
                isCellular = isCellular,
                downstreamKbps = downstreamKbps,
                upstreamKbps = upstreamKbps,
            )
        }
    }

    override fun getAppEnvironment(): Result<AppEnvironmentDto> {
        return runCatching {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

            AppEnvironmentDto(
                appVersion = "${packageInfo.versionName}($versionCode)",
                osVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                lastExitReason = getLastExitReason(),
            )
        }
    }

    // toString 만 숨은 subreason 까지 담는다. 못 읽어도 나머지 환경 정보는 남긴다.
    // 기기 전체가 꺼지면 기록이 남지 않아, 재부팅 뒤 첫 실행에는 이번 종료와 무관한 예전 기록이 나온다.
    private fun getLastExitReason(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = activityManager.getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull()
                ?: return@runCatching null
            val bootTime = System.currentTimeMillis() - SystemClock.elapsedRealtime()
            "beforeBoot=${info.timestamp < bootTime} $info"
        }.getOrNull()
    }

    // 시스템 서버를 거치는 호출이고 프로세스 안에서는 바뀌지 않는다.
    private val cachedBootId: Result<String?> by lazy {
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT).toString() }
    }

    /** 기기가 다시 켜질 때마다 바뀌고, 같은 부팅 안에서는 앱을 다시 띄워도 같아야 한다. */
    override fun getBootId(): Result<String?> = cachedBootId

    override fun getExternalDisplays(): Result<List<ExternalDisplayDto>> = runCatching {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.displays
            .filter { it.displayId != Display.DEFAULT_DISPLAY }
            .map { ExternalDisplayDto(width = it.mode.physicalWidth, height = it.mode.physicalHeight) }
    }
}
