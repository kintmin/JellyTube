package com.kintmin.data.data_migration

/** 기기에서 가져온 곡의 source. 내용 해시라 같은 파일은 어느 길로 들어와도 같은 곡이다. */
internal const val SHARED_AUDIO_SOURCE_PREFIX = "quickShare://sha256/"

/**
 * 그 자리에서 읽는 곡을 보낼 때의 음원 파일 이름. 받는 기기는 이 이름으로 앱 음원 폴더에 만들므로 내용
 * 해시로 지어 다른 파일과 겹치지 않게 하고, 받는 쪽이 확장자로 재생 가능 여부를 가르므로 원본 확장자를 붙인다.
 */
internal object ExternalAudioTransferFileName {

    fun of(source: String, externalAudioFileName: String): String {
        val hash = source.removePrefix(SHARED_AUDIO_SOURCE_PREFIX)
        val ext = externalAudioFileName.substringAfterLast('.', missingDelimiterValue = "")
        return if (ext.isEmpty()) hash else "$hash.$ext"
    }

    fun sourceOf(fileName: String): String = SHARED_AUDIO_SOURCE_PREFIX + fileName.substringBeforeLast('.')
}
