package com.kintmin.presentation.ui.listening_mode.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.effect.RainEffectGlass
import com.kintmin.presentation.ui.listening_mode.glassPlateBorder
import com.kintmin.presentation.ui.listening_mode.glassPlateFill

/** 화면에 떠 있는 유리 판들의 자리. 렌더러가 그 아래를 흐리게 그린다. */
@Stable
class GlassPlateRegistry {
    private val plates = mutableStateMapOf<String, Pair<Rect, Float>>()

    fun put(key: String, bounds: Rect, radiusPx: Float) {
        plates[key] = bounds to radiusPx
    }

    fun remove(key: String) {
        plates.remove(key)
    }

    /** [screen] 은 렌더러 표면의 크기다. 표면이 화면을 꽉 채우므로 루트 좌표를 그대로 나눈다. */
    fun toGlass(screen: IntSize): List<RainEffectGlass> {
        if (screen.width == 0 || screen.height == 0) return emptyList()
        val w = screen.width.toFloat()
        val h = screen.height.toFloat()
        return plates.values.map { (rect, radius) ->
            RainEffectGlass(rect.left / w, rect.top / h, rect.width / w, rect.height / h, radius / h)
        }
    }
}

@Composable
fun rememberGlassPlateRegistry(): GlassPlateRegistry = remember { GlassPlateRegistry() }

/** 유리 판 하나. 흐림은 렌더러가, 옅은 막과 테두리는 이쪽이 그린다. */
@Composable
fun GlassPlate(
    registry: GlassPlateRegistry,
    key: String,
    shape: CornerBasedShape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    DisposableEffect(registry, key) {
        onDispose { registry.remove(key) }
    }
    Box(
        modifier = modifier
            .onGloballyPositioned {
                val bounds = it.boundsInRoot()
                // 렌더러는 모서리 하나의 반지름만 받는다. 유리 판은 네 모서리가 같다.
                registry.put(key, bounds, shape.topStart.toPx(bounds.size, density))
            }
            .background(glassPlateFill, shape)
            .border(1.dp, glassPlateBorder, shape),
        content = content,
    )
}

@Preview
@Composable
private fun GlassPlatePreview() {
    JellyTubeTheme {
        GlassPlate(registry = rememberGlassPlateRegistry(), key = "preview", shape = MaterialTheme.shapes.large) {
            Text(modifier = Modifier.padding(16.dp), text = "유리 판", color = JellyTubeTheme.colors.overlayContent)
        }
    }
}
