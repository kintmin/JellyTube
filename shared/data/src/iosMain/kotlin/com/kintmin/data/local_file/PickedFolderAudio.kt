package com.kintmin.data.local_file

import kotlin.io.encoding.Base64

/** 고른 폴더 안의 음원 하나. 폴더는 bookmark 로만 다시 열리므로 곡마다 함께 싣는다. */
internal data class PickedFolderAudio(val bookmark: String, val fileName: String) {

    fun encode(): String = "$PREFIX${base64.encode(fileName.encodeToByteArray())}:$bookmark"

    companion object {
        private const val PREFIX = "pickedFolderAudio:"
        private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

        /** 이 형식이 아니면 null. */
        fun decode(value: String): PickedFolderAudio? {
            if (!value.startsWith(PREFIX)) return null
            val body = value.removePrefix(PREFIX)
            val name = body.substringBefore(':', "").ifEmpty { return null }
            val bookmark = body.substringAfter(':', "").ifEmpty { return null }
            val fileName = runCatching { base64.decode(name).decodeToString() }.getOrNull() ?: return null
            return PickedFolderAudio(bookmark, fileName)
        }
    }
}
