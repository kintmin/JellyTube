package com.kintmin.presentation.platform.share

import android.content.ClipData
import android.content.ComponentName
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
    val uri = shareableAudioUri(location, title, artist)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        // createChooser 는 ClipData 의 권한만 시트로 옮긴다. 없으면 시트가 파일 이름을 읽지 못한다.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, null)
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, ownShareTargets(sendIntent))
    startActivity(chooser)
}.isSuccess

/** 이 앱도 음원 공유를 받는다. 시트에서 고르면 비밀 곡의 사본이 드러난 플레이리스트에 담길 수 있다. */
private fun Context.ownShareTargets(sendIntent: Intent): Array<ComponentName> =
    packageManager.queryIntentActivities(Intent(sendIntent).setPackage(packageName), 0)
        .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
        .toTypedArray()

/** 기기 원본은 이미 content URI 라 그대로 넘기고, 앱 파일은 UUID 파일명 대신 표시 이름을 붙인다. */
private fun Context.shareableAudioUri(location: String, title: String, artist: String): Uri {
    val uri = location.toUri()
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        // 원본이 사라졌으면 시트를 띄우기 전에 여기서 실패한다.
        contentResolver.openAssetFileDescriptor(uri, "r")?.close()
        return uri
    }
    val file = File(location)
    // FileProvider 는 파일이 없어도 URI 를 준다.
    check(file.isFile) { "공유할 음원 파일을 찾을 수 없습니다." }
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
