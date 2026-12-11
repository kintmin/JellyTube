package com.kintmin.data.local_file

import android.content.ContentResolver
import android.net.Uri
import androidx.core.net.toUri
import java.io.File

internal fun String.isContentUri(): Boolean = startsWith("${ContentResolver.SCHEME_CONTENT}:")

/** 그 자리에서 읽는 곡의 원본은 파일 경로가 아니라 content URI 다. */
internal fun String.toAudioUri(): Uri = if (isContentUri()) toUri() else Uri.fromFile(File(this))
