package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kintmin.domain.app_setting.model.ListeningModeCover

/** 전력을 가른 것은 렌더러가 아니라 프레임 수와 픽셀 수였다. 두 플랫폼의 렌더러가 이 값을 받아 그린다. */
internal const val RAIN_EFFECT_FRAMES_PER_SECOND = 30
internal const val RAIN_EFFECT_RESOLUTION_SCALE = 0.5f

/** 이펙트 아래를 흐리게 그릴 판 하나. 모두 화면 대비 비율이고 [radius] 는 화면 높이 대비다. */
data class RainEffectGlass(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val radius: Float,
)

/**
 * 표지 위에 비를 내리는 네이티브 표면. 화면을 꽉 채워 놓는다.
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
    onCoverAspect: (Float) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
)
