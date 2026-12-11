package com.kintmin.data.local_file

/** 선택기·공유로 받은 주소를 `MediaStore` 음원 항목 주소로 바꾼다. 음원 항목이 아니면 null 이다. */
internal object MediaStoreAudioUri {

    private const val MEDIA_STORE_PREFIX = "content://media/"
    private const val MEDIA_DOCUMENT_PREFIX = "content://com.android.providers.media.documents/document/"
    private const val AUDIO_DOCUMENT_ID_PREFIX = "audio:"

    fun of(uriString: String): String? = when {
        uriString.startsWith(MEDIA_STORE_PREFIX) -> uriString.takeIf { "/audio/media/" in it }
        uriString.startsWith(MEDIA_DOCUMENT_PREFIX) -> {
            val documentId = uriString.removePrefix(MEDIA_DOCUMENT_PREFIX).replace("%3A", ":", ignoreCase = true)
            documentId.removePrefix(AUDIO_DOCUMENT_ID_PREFIX)
                .takeIf { documentId.startsWith(AUDIO_DOCUMENT_ID_PREFIX) && it.isNotEmpty() && it.all(Char::isDigit) }
                ?.let { "${MEDIA_STORE_PREFIX}external/audio/media/$it" }
        }
        else -> null
    }
}
