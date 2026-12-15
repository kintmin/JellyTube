package com.kintmin.presentation.platform.effect

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kintmin.domain.listening_mode.model.ListeningModeCamera
import com.kintmin.domain.listening_mode.model.ListeningModeCover
import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeScreenEffect
import com.kintmin.domain.listening_mode.model.ListeningModeWeather

/** 두 플랫폼의 렌더러가 이 값을 받아 그린다. */
internal const val RAIN_EFFECT_FRAMES_PER_SECOND = 30
internal const val RAIN_EFFECT_RESOLUTION_SCALE = 0.5f

/** 필름은 초당 12장처럼 끊어 바뀐다. 그보다 자주 그려도 같은 장이 반복될 뿐이다. */
internal const val FILM_FRAMES_PER_SECOND = 12

/** 이펙트 아래를 흐리게 그릴 판 하나. 모두 화면 대비 비율이고 [radius] 는 화면 높이 대비다. */
data class RainEffectGlass(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val radius: Float,
)

/** 깨진 덩어리 하나. 위아래는 화면 높이 대비, 좌우와 [shift] 는 화면 너비 대비다. */
data class RainEffectGlitch(
    val top: Float,
    val bottom: Float,
    val left: Float,
    val right: Float,
    val shift: Float,
    val strength: Float,
) {
    companion object {
        val NONE = RainEffectGlitch(0f, 0f, 0f, 0f, 0f, 0f)
    }
}

/** 렌더러에 넘기는 이펙트. 값은 enum 의 ordinal 이고 Rust 가 같은 순서로 읽는다. */
data class RainEffectSettings(
    val weather: Int,
    val screen: Int,
    val camera: Int,
    val isCameraPaused: Boolean,
) {
    /** 매 프레임 그려야 하는지. 글리치는 띠가 지나갈 때만 그리므로 움직이는 것으로 치지 않는다. */
    fun animates(): Boolean = movesSmoothly() || screen == ListeningModeScreenEffect.FILM.ordinal

    /** 매 프레임 그릴 때의 프레임 수. 필름만 움직이면 필름이 바뀌는 속도로 충분하다. */
    fun framesPerSecond(): Int = if (movesSmoothly()) RAIN_EFFECT_FRAMES_PER_SECOND else FILM_FRAMES_PER_SECOND

    private fun movesSmoothly(): Boolean =
        weather != ListeningModeWeather.NONE.ordinal ||
            (camera == ListeningModeCamera.SWAY.ordinal && !isCameraPaused) ||
            screen == ListeningModeScreenEffect.DROPS.ordinal

    companion object {
        val NONE = RainEffectSettings(0, 0, 0, false)

        fun of(effects: ListeningModeEffects, isCameraPaused: Boolean) = RainEffectSettings(
            weather = effects.weather.ordinal,
            screen = effects.screen.ordinal,
            camera = effects.camera.ordinal,
            isCameraPaused = isCameraPaused,
        )
    }
}

/**
 * 표지 위에 날씨와 화면 이펙트를 그리는 네이티브 표면. 화면을 꽉 채워 글씨 뒤에 놓는다. 누르기는 받지 않는다.
 *
 * @param shiftX 번인을 피해 화면 전체를 옮기는 양(화면 너비 대비).
 * @param onCoverAspect 표지를 읽으면 그 비율(너비 ÷ 높이)을 알린다.
 * @param onUnavailable 이 기기에서 렌더러를 만들 수 없을 때 한 번 부른다. 그 뒤로는 아무것도 그리지 않는다.
 */
@Composable
expect fun RainEffectSurface(
    coverImagePath: String?,
    cover: ListeningModeCover,
    shiftX: Float,
    shiftY: Float,
    glass: List<RainEffectGlass>,
    settings: RainEffectSettings,
    glitch: RainEffectGlitch?,
    onCoverAspect: (Float) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
)
