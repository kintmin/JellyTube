package com.kintmin.jellytube.poc

import android.content.Context
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.util.Log

// 1초마다 전류를 읽어 10초 평균을 로그로 남긴다. 단위(µA/mA)와 부호는 기기마다 달라 원시값 그대로 남기고 해석은 읽는 쪽이 한다.
internal class PowerSampler(context: Context) {
    private val battery = context.getSystemService(BatteryManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var count = 0
    private var sumMicroAmp = 0L

    private val tick = object : Runnable {
        override fun run() {
            val now = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            if (now != Int.MIN_VALUE) {
                sumMicroAmp += now
                count++
            }
            if (count == WINDOW) {
                val charge = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                Log.i(TAG, "current_raw_avg10s=${sumMicroAmp.toDouble() / count} charge_uAh=$charge")
                count = 0
                sumMicroAmp = 0
            }
            handler.postDelayed(this, 1000L)
        }
    }

    fun start() = handler.postDelayed(tick, 1000L)

    fun stop() = handler.removeCallbacks(tick)

    private companion object {
        const val TAG = "ShaderPoc"
        const val WINDOW = 10
    }
}
