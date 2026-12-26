package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/** 가려진 것만 민다. 이미 다 보이는 것은 그대로 두어, 누르던 것이 손가락 밑에서 밀려나지 않게 한다. */
internal suspend fun LazyListState.animateScrollToShow(index: Int) {
    // 처음 그리기 전에는 무엇이 보이는지 모른다.
    snapshotFlow { layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
    // 울리는 것이 고른 것 다음으로 넘어가도 고른 것이 남아 있게, 자리가 되면 바로 앞 것까지 보인다.
    if (!isShown(index) && index > firstVisibleItemIndex) animateScrollToItem(index - 1)
    if (!isShown(index)) animateScrollToItem(index)
}

private fun LazyListState.isShown(index: Int): Boolean {
    val info = layoutInfo
    return info.visibleItemsInfo.any {
        it.index == index && it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset
    }
}
