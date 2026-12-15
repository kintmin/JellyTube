package com.kintmin.presentation.platform.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

actual suspend fun decodeThumbnailImage(imageFileFullPath: String, maxSidePx: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            // 원본을 그대로 펴면 카메라 사진에서 수십~수백 MB 가 된다.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imageFileFullPath, bounds)

            BitmapFactory.decodeFile(
                imageFileFullPath,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxSidePx)
                    // 하드웨어 비트맵은 그리기 대상이 될 수 없다. 편집은 픽셀을 읽고 쓴다.
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            )?.asImageBitmap()
        }.getOrNull()
    }

actual suspend fun decodeThumbnailImageBytes(imageData: ByteArray, maxSidePx: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(imageData, 0, imageData.size, bounds)

            BitmapFactory.decodeByteArray(
                imageData,
                0,
                imageData.size,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxSidePx)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            )?.asImageBitmap()
        }.getOrNull()
    }

actual suspend fun encodeThumbnailImage(bitmap: ImageBitmap, lossless: Boolean): EncodedThumbnailImage? =
    withContext(Dispatchers.IO) {
        runCatching {
            val format = when {
                lossless -> Bitmap.CompressFormat.PNG
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Bitmap.CompressFormat.WEBP_LOSSY
                else -> {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }

            ByteArrayOutputStream().use { stream ->
                if (!bitmap.asAndroidBitmap().compress(format, THUMBNAIL_IMAGE_QUALITY, stream)) {
                    error("그림을 담을 수 없습니다.")
                }
                EncodedThumbnailImage(
                    bytes = stream.toByteArray(),
                    ext = if (lossless) "png" else "webp",
                )
            }
        }.getOrNull()
    }

/** 2의 거듭제곱으로만 줄어드므로 결과의 긴 변은 [maxSidePx] 의 절반에서 [maxSidePx] 사이다. */
private fun sampleSizeFor(width: Int, height: Int, maxSidePx: Int): Int {
    var sampleSize = 1
    while (maxOf(width, height) / sampleSize > maxSidePx) sampleSize *= 2
    return sampleSize
}
