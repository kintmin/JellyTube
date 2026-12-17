package com.kintmin.presentation.platform.device

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIDevice
import platform.UIKit.UIDeviceBatteryLevelDidChangeNotification
import platform.UIKit.UIDeviceBatteryState
import platform.UIKit.UIDeviceBatteryStateDidChangeNotification

@Composable
actual fun rememberBatteryState(): BatteryState {
    var state by remember { mutableStateOf(BatteryState(level = null, isCharging = false)) }
    DisposableEffect(Unit) {
        val device = UIDevice.currentDevice
        val wasMonitoring = device.batteryMonitoringEnabled
        device.batteryMonitoringEnabled = true
        state = device.toBatteryState()
        val center = NSNotificationCenter.defaultCenter
        val observers = listOf(UIDeviceBatteryLevelDidChangeNotification, UIDeviceBatteryStateDidChangeNotification).map {
            center.addObserverForName(it, `object` = null, queue = NSOperationQueue.mainQueue) { _ ->
                state = device.toBatteryState()
            }
        }
        onDispose {
            observers.forEach(center::removeObserver)
            device.batteryMonitoringEnabled = wasMonitoring
        }
    }
    return state
}

private fun UIDevice.toBatteryState() = BatteryState(
    // 읽을 수 없으면 -1 이다(시뮬레이터 등).
    level = batteryLevel.takeIf { it >= 0f }?.let { (it * 100).toInt() },
    isCharging = batteryState == UIDeviceBatteryState.UIDeviceBatteryStateCharging ||
        batteryState == UIDeviceBatteryState.UIDeviceBatteryStateFull,
)
