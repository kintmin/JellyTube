package com.kintmin.presentation.ui.audio_add

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val RECENT_SHELF_START_PADDING = 16.dp
val RECENT_SHELF_GAP = 12.dp
private val RECENT_SHELF_MAX_CARD_WIDTH = 160.dp

// 두 장 반 남짓(2.75장)을 보여 마지막 카드가 1/4 잘리게 한다 — 옆으로 더 있다는 신호다.
fun recentShelfCardWidth(maxWidth: Dp): Dp =
    minOf((maxWidth - RECENT_SHELF_START_PADDING - RECENT_SHELF_GAP * 2) / 2.75f, RECENT_SHELF_MAX_CARD_WIDTH)
