package com.kintmin.presentation.platform.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.kintmin.presentation.platform.image.EncodedThumbnailImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SHARE_DIR_NAME = "shared_image"

/** 받은 앱이 언제 다 읽는지 알 길이 없어, 넘긴 파일은 다음에 공유할 때 지운다. */
private suspend fun Context.shareImage(image: EncodedThumbnailImage, title: String): Boolean {
    val dir = File(cacheDir, SHARE_DIR_NAME)
    val file = File(dir, shareFileName(title, artist = "", ext = image.ext))
    val isWritten = withContext(Dispatchers.IO) {
        runCatching {
            dir.deleteRecursively()
            dir.mkdirs()
            file.writeBytes(image.bytes)
        }.isSuccess
    }
    return isWritten && runCatching {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/${image.ext}"
            putExtra(Intent.EXTRA_STREAM, uri)
            // createChooser 는 ClipData 의 권한만 시트로 옮긴다. 없으면 시트가 그림을 미리 보여 주지 못한다.
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(sendIntent, null))
    }.isSuccess
}

@Composable
actual fun rememberImageSharer(): ImageSharer {
    val context = LocalContext.current
    return remember(context) { ImageSharer { image, title -> context.shareImage(image, title) } }
}
