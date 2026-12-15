package com.kintmin.presentation.platform.image

import coil3.Bitmap

/** [com.kintmin.presentation.platform.image.boxBlur] 로 흐린 새 비트맵. 픽셀을 꺼내고 넣는 길만 플랫폼마다 다르다. */
internal expect fun blurArtworkBitmap(input: Bitmap, radius: Int): Bitmap
