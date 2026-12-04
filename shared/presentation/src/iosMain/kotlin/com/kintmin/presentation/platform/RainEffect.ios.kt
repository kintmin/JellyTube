package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.kintmin.domain.app_setting.model.ListeningModeCover
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.theme.artworkBackdropFallback
import org.koin.compose.koinInject

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun RainEffectSurface(
    coverImagePath: String?,
    cover: ListeningModeCover,
    shiftX: Float,
    shiftY: Float,
    glass: List<RainEffectGlass>,
    settings: RainEffectSettings,
    isFront: Boolean,
    glitch: RainEffectGlitch?,
    onCoverAspect: (Float) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier,
) {
    val factory = koinInject<IosRainEffectViewFactory>()
    val latestOnCoverAspect by rememberUpdatedState(onCoverAspect)
    val latestOnUnavailable by rememberUpdatedState(onUnavailable)
    val effect = remember(factory, isFront) {
        factory.create(
            framesPerSecond = RAIN_EFFECT_FRAMES_PER_SECOND,
            resolutionScale = RAIN_EFFECT_RESOLUTION_SCALE,
            maxCoverSide = ThumbnailEditDocument.MAX_SIDE_PX,
            isFront = isFront,
            onCoverAspect = { latestOnCoverAspect(it) },
            onUnavailable = { latestOnUnavailable() },
        )
    }
    DisposableEffect(effect) { onDispose { effect.release() } }
    val readsCover = settings.readsCover(isFront)
    LaunchedEffect(effect, coverImagePath, readsCover) {
        effect.setCover(coverImagePath.takeIf { readsCover }, artworkBackdropFallback[1].toArgb())
    }

    UIKitView(
        factory = { effect.view },
        modifier = modifier,
        update = {
            effect.setView(cover.zoom, cover.centerX, cover.centerY, shiftX, shiftY)
            effect.setGlass(glass.flatMap { listOf(it.x, it.y, it.width, it.height, it.radius) })
            effect.setEffects(settings)
            effect.setGlitch(glitch ?: RainEffectGlitch.NONE)
        },
        // 누르기는 Compose 가 받는다. 글씨 앞의 층만 Compose 위에 겹친다.
        properties = UIKitInteropProperties(
            interactionMode = null,
            isNativeAccessibilityEnabled = false,
            placedAsOverlay = isFront,
        ),
    )
}
