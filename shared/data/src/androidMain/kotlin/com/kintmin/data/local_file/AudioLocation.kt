package com.kintmin.data.local_file

import android.content.ContentResolver
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File

/** 원본은 앱 폴더의 경로이거나 기기에 있는 원본의 content URI 다. 문자열 하나로 둘을 가른다. */
fun audioLocationUri(location: String): Uri =
    if (location.startsWith("${ContentResolver.SCHEME_CONTENT}://")) Uri.parse(location) else Uri.fromFile(File(location))

/** 경로만 받는 `setDataSource(String)` 은 content URI 를 열지 못한다. */
internal fun MediaExtractor.setAudioSource(context: Context, location: String) =
    setDataSource(context, audioLocationUri(location), null)

internal fun MediaMetadataRetriever.setAudioSource(context: Context, location: String) =
    setDataSource(context, audioLocationUri(location))
