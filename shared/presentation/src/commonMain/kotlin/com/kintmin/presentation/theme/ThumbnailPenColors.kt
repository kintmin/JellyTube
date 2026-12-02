package com.kintmin.presentation.theme

import androidx.compose.ui.graphics.Color

/**
 * 펜으로 칠할 색.
 *
 * **UI 색이 아니라 사용자가 그림에 쓰는 물감이라 테마를 따르지 않는다** — 밝은 테마로 바꿨다고
 * 그려 둔 선의 색이 달라지면 안 된다. 그래서 여기 값이 그대로 문서에 들어간다.
 */
val thumbnailPenColors: List<Color> = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF000000),
    Color(0xFFE53935),
    Color(0xFFFB8C00),
    Color(0xFFFDD835),
    Color(0xFF43A047),
    Color(0xFF00ACC1),
    Color(0xFF1E88E5),
    Color(0xFF5E35B1),
    Color(0xFFD81B60),
    Color(0xFF8D6E63),
    Color(0xFF9E9E9E),
)
