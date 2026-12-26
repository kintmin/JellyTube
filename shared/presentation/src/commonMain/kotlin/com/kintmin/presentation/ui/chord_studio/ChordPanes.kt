package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.layout.SideColumnWidth

/**
 * 세로에서는 [options] 가 목록과 함께 스크롤되고, 가로에서는 [topBar] 와 함께 왼쪽 기둥에 선다. [pinned] 와 [pinnedBelow] 는 늘 목록
 * 위에 있다. 가로의 제목줄은 좁은 기둥이라 단추까지 두면 제목이 잘린다. 그래서 [sideActions] 를 창의 오른쪽 위, [pinned] 옆에 둔다.
 */
@Composable
internal fun ChordPanes(
    isSideBySide: Boolean,
    topBar: @Composable () -> Unit,
    options: @Composable (Modifier) -> Unit,
    listState: LazyListState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    sideActions: @Composable () -> Unit = {},
    pinned: @Composable () -> Unit = {},
    pinnedBelow: @Composable () -> Unit = {},
    items: LazyListScope.() -> Unit,
) {
    val contentPadding = PaddingValues(bottom = bottomPadding)
    if (isSideBySide) {
        Row(modifier = modifier) {
            Column(modifier = Modifier.width(SideColumnWidth).fillMaxHeight()) {
                topBar()
                options(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(contentPadding))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row {
                    Column(modifier = Modifier.weight(1f)) { pinned() }
                    sideActions()
                }
                pinnedBelow()
                LazyColumn(modifier = Modifier.weight(1f), state = listState, contentPadding = contentPadding, content = items)
            }
        }
    } else {
        Column(modifier = modifier) {
            pinned()
            pinnedBelow()
            LazyColumn(modifier = Modifier.weight(1f), state = listState, contentPadding = contentPadding) {
                item { options(Modifier) }
                items()
            }
        }
    }
}

@Preview
@Composable
private fun ChordPanesPreview() {
    JellyTubeTheme {
        ChordPanes(
            isSideBySide = false,
            topBar = {},
            pinned = { Text("이은 화음") },
            options = { Text(modifier = it, text = "고르는 줄") },
            listState = rememberLazyListState(),
            bottomPadding = 0.dp,
        ) {
            item { Text("추천") }
        }
    }
}
