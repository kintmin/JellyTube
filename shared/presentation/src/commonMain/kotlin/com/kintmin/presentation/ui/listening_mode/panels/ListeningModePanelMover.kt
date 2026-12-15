package com.kintmin.presentation.ui.listening_mode.panels

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModeSnap
import com.kintmin.domain.listening_mode.rule.ListeningModePlacement

/** 조작부의 가운데가 화면 가운데에서 이만큼 안이면 가운데에 붙는다. */
private val CENTER_SNAP = 12.dp

/** 조작부를 끌고 크기를 바꾸는 동안의 상태. 화면 밖으로 나가지 않게 끌어 맞춘 자리를 돌려준다. */
@Stable
class ListeningModePanelMover internal constructor(private val snapPx: Float) {
    internal var screen: IntSize = IntSize.Zero

    // 끄는 동안 손가락이 간 자리. 붙인 자리에서 다시 더하면 가운데에 붙은 채 빠져나오지 못한다.
    private var dragRaw: ListeningModePanel? = null

    var snap by mutableStateOf<ListeningModeSnap?>(null)
        private set

    fun heightFraction(px: Int): Float = if (screen.height == 0) 0f else px / screen.height.toFloat()

    fun move(
        current: ListeningModePanel,
        dx: Float,
        dy: Float,
        heightPx: Int,
        minWidth: Float = ListeningModePlacement.MIN_PANEL_WIDTH,
        maxWidth: Float = 1f,
    ): ListeningModePanel {
        val start = dragRaw ?: current
        val raw = start.copy(x = start.x + dx / screen.width, y = start.y + dy / screen.height)
        dragRaw = raw
        val h = heightFraction(heightPx)
        val snapped = ListeningModePlacement.snapToCenter(
            ListeningModePlacement.clampPanel(raw, h, minWidth, maxWidth), h, snapPx / screen.width, snapPx / screen.height,
        )
        snap = snapped
        return ListeningModePlacement.clampPanel(snapped.panel, h, minWidth, maxWidth)
    }

    /** [start] 는 손잡이를 잡을 때의 자리다. */
    fun resize(
        start: ListeningModePanel,
        totalDx: Float,
        heightPx: Int,
        minWidth: Float = ListeningModePlacement.MIN_PANEL_WIDTH,
        maxWidth: Float = 1f,
    ): ListeningModePanel = ListeningModePlacement.clampPanel(
        start.copy(width = start.width + totalDx / screen.width),
        heightFraction(heightPx),
        minWidth,
        maxWidth,
    )

    fun end() {
        dragRaw = null
        snap = null
    }
}

@Composable
fun rememberListeningModePanelMover(screen: IntSize): ListeningModePanelMover {
    val snapPx = with(LocalDensity.current) { CENTER_SNAP.toPx() }
    return remember(snapPx) { ListeningModePanelMover(snapPx) }.also { it.screen = screen }
}
