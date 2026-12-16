package com.kintmin.presentation.platform.effect

import com.kintmin.domain.listening_mode.model.ListeningModeCamera
import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeScreenEffect
import com.kintmin.domain.listening_mode.model.ListeningModeWeather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RainEffectSettingsTest {

    private fun settings(
        weather: ListeningModeWeather = ListeningModeWeather.NONE,
        screen: ListeningModeScreenEffect = ListeningModeScreenEffect.NONE,
        camera: ListeningModeCamera = ListeningModeCamera.NONE,
        isCameraPaused: Boolean = false,
    ) = RainEffectSettings.of(ListeningModeEffects(weather, screen, camera), isCameraPaused)

    @Test
    fun `모두 없음이면 매 프레임 그리지 않는다`() {
        assertFalse(settings().animates())
    }

    @Test
    fun `날씨·움직이는 카메라·물방울·필름이 있으면 매 프레임 그린다`() {
        assertTrue(settings(weather = ListeningModeWeather.DUST).animates())
        assertTrue(settings(camera = ListeningModeCamera.SWAY).animates())
        assertTrue(settings(screen = ListeningModeScreenEffect.DROPS).animates())
        assertTrue(settings(screen = ListeningModeScreenEffect.FILM).animates())
        assertFalse(settings(camera = ListeningModeCamera.SWAY, isCameraPaused = true).animates())
    }

    @Test
    fun `글리치는 띠가 지나갈 때만 그린다`() {
        assertFalse(settings(screen = ListeningModeScreenEffect.GLITCH).animates())
    }

    /** 렌더러는 ordinal 로 받는다. 한쪽 순서만 바꾸면 다른 이펙트가 그려진다. */
    @Test
    fun `Kotlin enum 순서와 Rust enum 순서가 같다`() {
        val rust = File("native/effect/src/lib.rs").readText()
        fun rustVariants(name: String) = Regex("""pub enum $name \{([^}]*)\}""").find(rust)!!.groupValues[1]
            .split(',').map { it.trim() }.filter { it.isNotEmpty() }
        fun kotlinNames(entries: List<Enum<*>>) = entries.map { e ->
            e.name.lowercase().split('_').joinToString("") { it.replaceFirstChar(Char::uppercase) }
        }

        assertEquals(rustVariants("Weather"), kotlinNames(ListeningModeWeather.entries))
        assertEquals(rustVariants("Screen"), kotlinNames(ListeningModeScreenEffect.entries))
        assertEquals(rustVariants("Camera"), kotlinNames(ListeningModeCamera.entries))
    }
}
