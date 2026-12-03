package com.kintmin.presentation.ui.thumbnail_edit.palette

/** 한 줄에 현재색 칩과 함께 들어가는 만큼이다. 폭 360dp 폰에서 44dp 칩이 다섯 개까지 맞는다. */
const val THUMBNAIL_RECENT_COLOR_COUNT = 4

/** 방금 쓴 색을 맨 앞에 둔다. 이미 있던 색은 앞으로 옮기고, 넘치면 가장 오래된 것을 민다. */
fun List<Int>.withRecentColor(argb: Int): List<Int> {
    val color = argb or OPAQUE_ALPHA
    return (listOf(color) + filter { it != color }).take(THUMBNAIL_RECENT_COLOR_COUNT)
}
