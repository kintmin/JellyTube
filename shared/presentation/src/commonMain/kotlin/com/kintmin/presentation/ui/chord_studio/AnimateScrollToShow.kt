package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/** 가려진 것만 맨 앞으로 민다. 이미 다 보이는 것은 그대로 두어, 누르던 것이 손가락 밑에서 밀려나지 않게 한다. */
internal suspend fun LazyListState.animateScrollToShow(index: Int) {
    // 처음 그리기 전에는 무엇이 보이는지 모른다.
    val info = snapshotFlow { layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
    val isShown = info.visibleItemsInfo.any {
        it.index == index && it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset
    }
    if (!isShown) animateScrollToItem(index)
}
