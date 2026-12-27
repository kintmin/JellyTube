package com.kintmin.presentation.platform.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.kintmin.presentation.platform.image.EncodedThumbnailImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL

private const val SHARE_DIR_NAME = "image-share"

/** 시트가 파일 이름을 보여 주므로 그림을 이름 붙인 임시 파일로 넘기고, 시트가 닫히면 지운다. */
private suspend fun shareImage(image: EncodedThumbnailImage, title: String): Boolean {
    val dir = NSTemporaryDirectory().toPath() / SHARE_DIR_NAME
    val path = dir / shareFileName(title, artist = "", ext = image.ext)
    val cleanUp = { runCatching { FileSystem.SYSTEM.deleteRecursively(dir) }; Unit }
    val isWritten = withContext(Dispatchers.IO) {
        cleanUp()
        runCatching {
            FileSystem.SYSTEM.createDirectories(dir)
            FileSystem.SYSTEM.write(path) { write(image.bytes) }
        }.isSuccess
    }
    val isStarted = isWritten && presentShareSheet(listOf(NSURL.fileURLWithPath(path.toString())), onFinished = cleanUp)
    if (!isStarted) cleanUp()
    return isStarted
}

@Composable
actual fun rememberImageSharer(): ImageSharer = remember { ImageSharer { image, title -> shareImage(image, title) } }
