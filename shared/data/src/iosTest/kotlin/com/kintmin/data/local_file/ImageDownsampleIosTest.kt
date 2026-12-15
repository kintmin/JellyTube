package com.kintmin.data.local_file

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.test.runTest
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSFileManager
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalForeignApi::class)
class ImageDownsampleIosTest {

    private val fileManager = FileManagerImpl()

    @Test
    fun `큰 이미지는 Android 와 같은 규칙으로 줄여 저장한다`() = runTest {
        assertEquals(ImageDownsample.targetLongSide(4000, 1000), savedLongSide(width = 4000, height = 1000))
    }

    @Test
    fun `상한 안의 이미지는 크기를 유지한다`() = runTest {
        assertEquals(2000, savedLongSide(width = 500, height = 2000))
    }

    private suspend fun savedLongSide(width: Int, height: Int): Int {
        val name = "downsample_test_${width}x$height"
        val ext = fileManager.saveImageWithCompression(png(width, height), name).getOrThrow()
        val path = fileManager.getImageFileFullPath("$name.$ext").getOrThrow()
        try {
            return UIImage.imageWithContentsOfFile(path)!!.size.useContents { maxOf(this.width, this.height).toInt() }
        } finally {
            NSFileManager.defaultManager.removeItemAtPath(path, error = null)
        }
    }

    private fun png(width: Int, height: Int): ByteArray {
        val format = UIGraphicsImageRendererFormat.defaultFormat().apply { scale = 1.0 }
        val image = UIGraphicsImageRenderer(size = CGSizeMake(width.toDouble(), height.toDouble()), format = format)
            .imageWithActions { context ->
                UIColor.redColor.setFill()
                context!!.fillRect(CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()))
            }
        return UIImagePNGRepresentation(image)!!.toByteArray()
    }
}
