package com.kintmin.presentation.gesture.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.abs

/**
 * 시간축을 가로로 펼친 화면들이 함께 쓰는 화면 범위(어디부터 얼마나 확대해서 보는지).
 * Composable에 둔다. 제스처마다 바뀌어서 UiState에 넣으면 매 프레임 상태가 복사된다.
 */
@Stable
class TimelineViewportState(
    /** 첫 화면에 보일 길이. null 이면 전체가 들어오게 맞춘다. */
    private val initialVisibleMs: Long? = null,
    /** 최대로 축소했을 때 보이는 길이(전체 길이 배수). 1보다 크면 끝 뒤로 여유 공간이 생긴다. */
    private val maxVisibleRatio: Float = MAX_VISIBLE_RATIO,
) {

    private companion object {

        /** 최대로 확대했을 때 화면 폭에 보이는 길이. */
        const val MIN_VISIBLE_MS = 1_000f

        /** 최대로 축소했을 때 보이는 길이(전체 길이 배수). 오른쪽에 여유 공간이 생긴다. */
        const val MAX_VISIBLE_RATIO = 3f

        /**
         * 첫 화면의 오른쪽 여유(전체 길이 비율). 끝 표시가 화면 끝에 붙으면 뒤로 끌 수 없고
         * 시스템 뒤로 가기 제스처와도 겹친다.
         */
        const val INITIAL_RIGHT_MARGIN_RATIO = 0.15f

        /** 재생선을 따라 화면을 넘길 때, 선을 화면 왼쪽에서 이만큼(화면 폭 비율) 띄워 둔다. */
        const val FOLLOW_LEFT_MARGIN_RATIO = 0.05f
    }

    var widthPx by mutableFloatStateOf(0f)
        private set

    /** 내용의 길이. 첫 화면 맞춤과 확대/이동 한계의 기준이다. */
    private var contentMs by mutableLongStateOf(0L)

    /** 화면 왼쪽 끝의 시각. */
    var visibleStartMs by mutableFloatStateOf(0f)
        private set

    /** 1px이 나타내는 시간. 작을수록 확대된 상태다. */
    var msPerPx by mutableFloatStateOf(1f)
        private set

    private var isFitted = false

    private val maxVisibleMs: Float get() = (contentMs * maxVisibleRatio).coerceAtLeast(MIN_VISIBLE_MS)

    /** 재생 중 사용자가 직접 화면을 움직이면 따라가기를 멈춘다. 손가락과 자동 이동이 싸우지 않게 한다. */
    private var isFollowPaused = false

    /** 손가락이 닿아 있는 동안에는 화면을 넘기지 않는다. 넘기면 손가락이 가만히 있어도 잡은 것이 튄다. */
    var isTouched = false

    val visibleEndMs: Float get() = visibleStartMs + widthPx * msPerPx

    fun updateWidth(widthPx: Float) {
        this.widthPx = widthPx
        fitIfNeeded()
    }

    fun updateContent(contentMs: Long) {
        this.contentMs = contentMs
        fitIfNeeded()
    }

    /** 처음 한 번만 [initialVisibleMs] 만큼, 없으면 전체가 화면 폭에 들어오도록 맞춘다. */
    private fun fitIfNeeded() {
        if (isFitted || widthPx <= 0f || contentMs <= 0L) return
        isFitted = true
        val visibleMs = initialVisibleMs?.toFloat()?.coerceIn(MIN_VISIBLE_MS, maxVisibleMs)
            ?: (contentMs * (1f + INITIAL_RIGHT_MARGIN_RATIO))
        msPerPx = visibleMs / widthPx
        visibleStartMs = 0f
    }

    fun xOf(ms: Long): Float = (ms - visibleStartMs) / msPerPx

    fun msAt(x: Float): Long = (visibleStartMs + x * msPerPx).toLong()

    /**
     * [x] 위치의 시각. [targetsMs] 중 화면 거리로 [radiusPx] 안에 있는 것이 있으면 가장 가까운 그 시각에 붙인다.
     *
     * 화면 거리로 재야 확대 정도와 상관없이 손에 같은 범위로 느껴진다.
     */
    fun snapMsAt(x: Float, targetsMs: List<Long>, radiusPx: Float): Long =
        targetsMs
            .map { it to abs(xOf(it) - x) }
            .filter { (_, distancePx) -> distancePx <= radiusPx }
            .minByOrNull { (_, distancePx) -> distancePx }
            ?.first
            ?: msAt(x)

    /**
     * 손가락이 [dxPx]만큼 움직였을 때 화면을 따라 옮긴다.
     *
     * 끄는 사이 내용이 짧아져 이미 한계 밖이면 더 나가지만 못하게 한다. 한계로 당기면 잡은 것이 튄다.
     */
    fun pan(dxPx: Float) {
        isFollowPaused = true
        visibleStartMs = (visibleStartMs - dxPx * msPerPx).coerceIn(0f, maxOf(maxStartMs(), visibleStartMs))
    }

    /** 손가락 사이 중심([focusX])이 가리키는 시각을 고정한 채 [zoom]배 확대한다. */
    fun zoom(zoom: Float, focusX: Float) {
        // 두 손가락이 같은 순간에 닿으면 가운데 자리가 아직 없다(NaN)
        if (widthPx <= 0f || zoom <= 0f || focusX.isNaN()) return
        isFollowPaused = true
        val focusMs = visibleStartMs + focusX * msPerPx
        msPerPx = (msPerPx / zoom).coerceIn(MIN_VISIBLE_MS / widthPx, maxVisibleMs / widthPx)
        visibleStartMs = (focusMs - focusX * msPerPx).coerceIn(0f, maxStartMs())
    }

    /** 재생을 새로 시작하면 다시 따라간다. */
    fun resumeFollow() {
        isFollowPaused = false
    }

    /**
     * 재생선 [positionMs]가 화면 밖으로 나가면 한 화면 넘긴다.
     *
     * 사용자가 화면을 옮겨 따라가기가 멈춘 상태면 넘기지 않는다. 선이 다시 화면 안으로 들어오면
     * 사용자가 그 자리를 보고 있다는 뜻이라 다시 따라간다.
     */
    fun follow(positionMs: Long) {
        if (widthPx <= 0f || isTouched) return
        if (positionMs >= visibleStartMs && positionMs <= visibleEndMs) {
            isFollowPaused = false
            return
        }
        if (isFollowPaused) return

        val leftMarginMs = widthPx * msPerPx * FOLLOW_LEFT_MARGIN_RATIO
        visibleStartMs = (positionMs - leftMarginMs).coerceIn(0f, maxStartMs())
    }

    /** [startMs]..[endMs] 가 다 보이지 않으면 그 앞쪽이 화면 왼쪽에 오게 옮긴다. */
    fun reveal(startMs: Long, endMs: Long) {
        if (widthPx <= 0f || isTouched || startMs >= visibleStartMs && endMs <= visibleEndMs) return
        isFollowPaused = true
        visibleStartMs = (startMs - widthPx * msPerPx * FOLLOW_LEFT_MARGIN_RATIO).coerceIn(0f, maxStartMs())
    }

    /** 0초 앞은 보여주지 않고, 오른쪽은 최대 축소 범위까지만 이동한다. */
    private fun maxStartMs(): Float =
        (contentMs * maxVisibleRatio - widthPx * msPerPx).coerceAtLeast(0f)
}

@Composable
fun rememberTimelineViewportState(): TimelineViewportState = remember { TimelineViewportState() }

@Composable
fun rememberTimelineViewportState(initialVisibleMs: Long, maxVisibleRatio: Float): TimelineViewportState =
    remember { TimelineViewportState(initialVisibleMs, maxVisibleRatio) }
