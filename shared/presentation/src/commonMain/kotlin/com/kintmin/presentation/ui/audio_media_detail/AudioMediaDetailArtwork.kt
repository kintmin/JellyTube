package com.kintmin.presentation.ui.audio_media_detail

import kotlin.math.roundToInt

/** 사진을 자르지 않고 폭에 맞춘 뒤, 처음에는 1:1 높이까지만 드러내도록 아래로 가려 둘 높이(px). */
internal fun initialArtworkHiddenHeight(widthPx: Int, aspectRatio: Float): Int =
    (widthPx / aspectRatio - widthPx).roundToInt().coerceAtLeast(0)
