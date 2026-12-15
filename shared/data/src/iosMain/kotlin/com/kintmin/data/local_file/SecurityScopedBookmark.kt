package com.kintmin.data.local_file

import kotlinx.cinterop.BooleanVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.create

/** 사용자가 고른 폴더는 security-scoped bookmark(base64)로만 다시 열린다. 접근은 [block] 동안만 연다. */
@OptIn(ExperimentalForeignApi::class)
internal inline fun <T> withBookmarkedFolder(
    bookmark: String,
    unavailable: () -> Nothing,
    block: (folder: NSURL, isStale: Boolean) -> T,
): T = memScoped {
    val data = NSData.create(base64EncodedString = bookmark, options = 0u) ?: unavailable()
    val stale = alloc<BooleanVar>()
    val folder = NSURL.URLByResolvingBookmarkData(
        bookmarkData = data,
        options = 0u,
        relativeToURL = null,
        bookmarkDataIsStale = stale.ptr,
        error = null,
    ) ?: unavailable()
    if (!folder.startAccessingSecurityScopedResource()) unavailable()
    try {
        block(folder, stale.value)
    } finally {
        folder.stopAccessingSecurityScopedResource()
    }
}
