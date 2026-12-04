package com.kintmin.presentation.platform

import com.kintmin.domain.app_setting.model.ListeningModeCamera
import com.kintmin.domain.app_setting.model.ListeningModeEffects
import com.kintmin.domain.app_setting.model.ListeningModeScreenEffect
import com.kintmin.domain.app_setting.model.ListeningModeWeather
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RainEffectSettingsTest {

    private fun settings(
        weather: ListeningModeWeather = ListeningModeWeather.NONE,
        screen: ListeningModeScreenEffect = ListeningModeScreenEffect.NONE,
        camera: ListeningModeCamera = ListeningModeCamera.NONE,
        isCameraPaused: Boolean = false,
    ) = RainEffectSettings.of(ListeningModeEffects(weather, screen, camera), isCameraPaused)

    @Test
    fun `모두 없음이면 어느 층도 매 프레임 그리지 않는다`() {
        assertFalse(settings().animates(isFront = false))
        assertFalse(settings().animates(isFront = true))
    }

    @Test
    fun `뒤 층은 날씨나 움직이는 카메라가 있을 때만 매 프레임 그린다`() {
        assertTrue(settings(weather = ListeningModeWeather.DUST).animates(isFront = false))
        assertTrue(settings(camera = ListeningModeCamera.SWAY).animates(isFront = false))
        assertFalse(settings(camera = ListeningModeCamera.SWAY, isCameraPaused = true).animates(isFront = false))
        assertFalse(settings(screen = ListeningModeScreenEffect.FILM).animates(isFront = false))
    }

    @Test
    fun `앞 층에서 글리치는 띠가 지나갈 때만 그린다`() {
        assertTrue(settings(screen = ListeningModeScreenEffect.DROPS).animates(isFront = true))
        assertTrue(settings(screen = ListeningModeScreenEffect.FILM).animates(isFront = true))
        assertFalse(settings(screen = ListeningModeScreenEffect.GLITCH).animates(isFront = true))
        assertFalse(settings(weather = ListeningModeWeather.RAIN).animates(isFront = true))
    }

    @Test
    fun `필름은 초당 12장으로 그리고 표지를 읽지 않는다`() {
        val film = settings(screen = ListeningModeScreenEffect.FILM)
        assertEquals(FILM_FRAMES_PER_SECOND, film.framesPerSecond(isFront = true))
        assertFalse(film.readsCover(isFront = true))
        assertEquals(RAIN_EFFECT_FRAMES_PER_SECOND, settings(screen = ListeningModeScreenEffect.DROPS).framesPerSecond(isFront = true))
        assertTrue(settings(screen = ListeningModeScreenEffect.DROPS).readsCover(isFront = true))
        assertTrue(film.readsCover(isFront = false))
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
