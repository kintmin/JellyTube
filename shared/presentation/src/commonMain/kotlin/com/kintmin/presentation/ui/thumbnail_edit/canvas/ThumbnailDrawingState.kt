package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import kotlin.math.roundToInt

/**
 * 지금 긋고 있는 획. **손을 뗄 때까지 문서에 들어가지 않는다** — 점 하나마다 문서를 바꾸면 그때마다
 * 캔버스를 다시 굽게 된다.
 */
@Stable
class ThumbnailDrawingState {

    private val _points = mutableStateListOf<ThumbnailPoint>()
    val points: List<ThumbnailPoint> get() = _points

    val isDrawing: Boolean get() = _points.isNotEmpty()

    fun start(documentPosition: Offset) {
        _points.clear()
        add(documentPosition)
    }

    fun add(documentPosition: Offset) {
        val point = ThumbnailPoint(
            x = documentPosition.x.roundToInt(),
            y = documentPosition.y.roundToInt(),
        )
        // 같은 점이 이어지면 담지 않는다. 도트 단위라 멈춰 있는 손가락이 점을 쌓는다.
        if (_points.lastOrNull() == point) return
        _points += point
    }

    fun take(): List<ThumbnailPoint> {
        val taken = _points.toList()
        _points.clear()
        return taken
    }

    fun cancel() {
        _points.clear()
    }
}

@Composable
fun rememberThumbnailDrawingState(): ThumbnailDrawingState = remember { ThumbnailDrawingState() }
