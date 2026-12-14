package com.kintmin.presentation.ui.listening_mode

import com.kintmin.presentation.platform.BatteryState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningModeScreenPolicyTest {

    @Test
    fun `재생 중에만 화면을 켜 둔다`() {
        assertTrue(shouldKeepListeningModeAwake(isPlaying = true, BatteryState(level = 80, isCharging = false)))
        assertFalse(shouldKeepListeningModeAwake(isPlaying = false, BatteryState(level = 80, isCharging = true)))
    }

    @Test
    fun `충전 중이 아니고 배터리가 낮으면 켜 두지 않는다`() {
        assertFalse(shouldKeepListeningModeAwake(true, BatteryState(level = KEEP_AWAKE_MIN_BATTERY - 1, isCharging = false)))
        assertTrue(shouldKeepListeningModeAwake(true, BatteryState(level = KEEP_AWAKE_MIN_BATTERY, isCharging = false)))
    }

    @Test
    fun `충전 중이면 배터리가 낮아도 켜 둔다`() {
        assertTrue(shouldKeepListeningModeAwake(true, BatteryState(level = 3, isCharging = true)))
    }

    @Test
    fun `배터리를 읽지 못하면 막지 않는다`() {
        assertTrue(shouldKeepListeningModeAwake(true, BatteryState(level = null, isCharging = false)))
    }

    @Test
    fun `번인 이동은 알아채지 못할 만큼 작다`() {
        (0 until 9).map(::burnInShiftAt).forEach {
            assertTrue(it.x.value in -3f..3f && it.y.value in -3f..3f)
        }
    }
}
