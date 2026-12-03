package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset

/**
 * 손가락이 닿아 있는 동안 집힐 색. **손을 뗄 때까지 아무것에도 넣지 않는다** — 돋보기가 미리 보여
 * 주고, 떼는 순간 한 번 넘어간다.
 */
@Stable
class ThumbnailEyedropperState {

    /** 손가락의 화면 좌표. 닿아 있지 않으면 null 이다. */
    var finger: Offset? by mutableStateOf(null)
        private set

    /** 손가락 밑의 픽셀. 캔버스 밖이면 null 이다. */
    var pixel: IntOffset? by mutableStateOf(null)
        private set

    /** [pixel] 의 합성된 색. 집을 수 없는 자리면 null 이다. */
    var colorArgb: Int? by mutableStateOf(null)
        private set

    val isActive: Boolean get() = finger != null

    fun move(finger: Offset, pixel: IntOffset?, colorArgb: Int?) {
        this.finger = finger
        this.pixel = pixel
        this.colorArgb = colorArgb
    }

    fun clear() {
        finger = null
        pixel = null
        colorArgb = null
    }
}

@Composable
fun rememberThumbnailEyedropperState(): ThumbnailEyedropperState = remember { ThumbnailEyedropperState() }
