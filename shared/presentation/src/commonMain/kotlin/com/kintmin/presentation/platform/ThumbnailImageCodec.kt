package com.kintmin.presentation.platform

import androidx.compose.ui.graphics.ImageBitmap

/** 썸네일 저장 품질. 양쪽 플랫폼이 같은 값을 쓰도록 여기 하나만 둔다. */
const val THUMBNAIL_IMAGE_QUALITY = 60

/**
 * 인코딩된 편집 결과. **확장자가 플랫폼마다 다르다** — 쓸 수 있는 인코더가 달라서다.
 * 그래서 저장하는 쪽은 확장자를 이 값에서 받아야 한다.
 */
class EncodedThumbnailImage(
    val bytes: ByteArray,
    val ext: String,
)

/**
 * 그림 파일을 편집 캔버스에 쓸 비트맵으로 읽는다. 긴 변이 [maxSidePx] 를 넘으면 그 안으로 줄인다.
 * 읽을 수 없으면 null — 그 레이어만 버리고 나머지로 연다.
 */
expect suspend fun decodeThumbnailImage(imageFileFullPath: String, maxSidePx: Int): ImageBitmap?

/** 갤러리에서 막 받아 온 바이트를 읽는다. 아직 어디에도 저장되지 않은 그림이다. */
expect suspend fun decodeThumbnailImageBytes(imageData: ByteArray, maxSidePx: Int): ImageBitmap?

/**
 * 그림을 저장할 바이트로 만든다. 만들 수 없으면 null.
 *
 * [lossless] 는 **가져온 그림을 보관할 때** 쓴다 — 투명한 자리를 지키고, 레이어를 옮길 때마다
 * 손실이 쌓이지 않게 한다. 마지막 결과는 바탕이 불투명하므로 손실 압축으로 담는다.
 */
expect suspend fun encodeThumbnailImage(
    bitmap: ImageBitmap,
    lossless: Boolean = false,
): EncodedThumbnailImage?
