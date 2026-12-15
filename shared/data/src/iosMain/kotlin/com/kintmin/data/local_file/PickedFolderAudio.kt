package com.kintmin.data.local_file

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/** 고른 폴더 안의 음원 하나. 이 문자열은 로그에 그대로 찍히므로 bookmark 대신 [PickedFolders] 의 키를 싣는다. */
internal data class PickedFolderAudio(val folderKey: String, val fileName: String) {

    fun encode(): String = "$PREFIX$folderKey/$fileName"

    companion object {
        private const val PREFIX = "pickedFolderAudio:"

        /** 이 형식이 아니면 null. 키에는 `/` 가 없어 첫 `/` 로 가른다. */
        fun decode(value: String): PickedFolderAudio? {
            if (!value.startsWith(PREFIX)) return null
            val body = value.removePrefix(PREFIX)
            val key = body.substringBefore('/', "").ifEmpty { return null }
            val fileName = body.substringAfter('/', "").ifEmpty { return null }
            return PickedFolderAudio(key, fileName)
        }
    }
}

/** 고른 폴더의 bookmark 를 메모리에만 둔다. 가져올 곡 목록도 메모리에만 있어 앱이 끝나면 함께 사라진다. */
internal class PickedFolders {
    private val lock = SynchronizedObject()
    private val bookmarks = mutableListOf<String>()

    fun register(bookmark: String): String = synchronized(lock) {
        bookmarks += bookmark
        bookmarks.lastIndex.toString()
    }

    fun bookmark(key: String): String? = synchronized(lock) {
        key.toIntOrNull()?.let(bookmarks::getOrNull)
    }
}
