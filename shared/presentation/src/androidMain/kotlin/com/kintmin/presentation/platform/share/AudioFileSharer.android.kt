package com.kintmin.presentation.platform.share

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

private fun Context.shareAudioFile(location: String, title: String, artist: String): Boolean = runCatching {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, shareableAudioUri(location, title, artist))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(sendIntent, null))
}.isSuccess

/** 기기 원본은 이미 content URI 라 그대로 넘기고, 앱 파일은 UUID 파일명 대신 표시 이름을 붙인다. */
private fun Context.shareableAudioUri(location: String, title: String, artist: String): Uri {
    val uri = location.toUri()
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        // 원본이 사라졌으면 시트를 띄우기 전에 여기서 실패한다.
        contentResolver.openAssetFileDescriptor(uri, "r")?.close()
        return uri
    }
    val file = File(location)
    return FileProvider.getUriForFile(
        this,
        "$packageName.fileprovider",
        file,
        shareFileName(title, artist, file.extension),
    )
}

@Composable
actual fun rememberAudioFileSharer(): AudioFileSharer {
    val context = LocalContext.current
    return remember(context) { AudioFileSharer { location, title, artist -> context.shareAudioFile(location, title, artist) } }
}
