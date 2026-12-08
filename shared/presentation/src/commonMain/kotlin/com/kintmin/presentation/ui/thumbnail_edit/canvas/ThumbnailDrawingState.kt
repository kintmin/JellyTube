package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import kotlin.math.roundToInt

/**
 * 지금 긋고 있는 획. **손을 뗄 때까지 문서에 들어가지 않는다** — 점 하나마다 문서를 바꾸면 그때마다
 * 캔버스를 다시 굽게 된다.
 */
@Stable
class ThumbnailDrawingState {

    private val _points = mutableStateListOf<ThumbnailPoint>()

    val livePoints: List<ThumbnailPoint> get() = _points

    /**
     * 문서에 넘겼지만 아직 구워지지 않은 획. 넘기는 순간 지우면 새 비트맵이 올 때까지 선이
     * 어디에도 없어 깜박인다.
     */
    var pendingPoints by mutableStateOf<List<ThumbnailPoint>>(emptyList())
        private set

    /**
     * 손가락이 닿아 있는지. **점 목록에서 유도하지 않는다** — 그러면 점이 하나 늘 때마다 이 값을
     * 읽는 화면이 다시 그려진다.
     */
    var isDrawing by mutableStateOf(false)
        private set

    /** 지금 획이 지우는 획인지. 넘긴 획이 구워질 때까지 그대로 둔다 — 그동안도 구멍으로 보여야 한다. */
    var isErasing by mutableStateOf(false)
        private set

    fun start(documentPosition: Offset, isErasing: Boolean = false) {
        _points.clear()
        this.isErasing = isErasing
        // 앞 획이 아직 구워지지 않았어도 새 획이 시작되면 그것이 보일 차례다.
        pendingPoints = emptyList()
        isDrawing = true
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

    /** 문서에 넘길 점. 미리보기는 [clearPending] 을 부를 때까지 그대로 둔다. */
    fun take(): List<ThumbnailPoint> {
        val taken = _points.toList()
        _points.clear()
        pendingPoints = taken
        isDrawing = false
        return taken
    }

    /**
     * 아직 구워지지 않은 지우개 획. 넘긴 것과 긋는 중인 것이 모두 들어간다 — 손을 떼도 새
     * 비트맵이 올 때까지 구멍이 메워지면 안 된다.
     */
    fun strokesInProgress(widthPx: Float): List<ThumbnailStroke.Erase> =
        listOf(pendingPoints, livePoints)
            .filter { it.isNotEmpty() }
            .map { ThumbnailStroke.Erase(points = it, widthPx = widthPx) }

    fun clearPending() {
        if (pendingPoints.isNotEmpty()) pendingPoints = emptyList()
    }

    fun cancel() {
        _points.clear()
        isDrawing = false
    }
}

@Composable
fun rememberThumbnailDrawingState(): ThumbnailDrawingState = remember { ThumbnailDrawingState() }
