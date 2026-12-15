package com.kintmin.data.remote.client.youtube.transfer

/** 유튜브 HLS 마스터 재생목록의 오디오 전용 렌디션(`#EXT-X-MEDIA:TYPE=AUDIO`). */
internal class HlsAudioRendition(val url: String, val itag: String?, val isDefault: Boolean) {

    companion object {

        /** 기본 트랙을 먼저, 그 안에서는 itag 234(고음질)를 233 보다 먼저 고른다. 없으면 null. */
        fun best(masterPlaylist: String, baseUrl: String): HlsAudioRendition? =
            masterPlaylist.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith(MEDIA_TAG) }
                .map { attributesOf(it.removePrefix(MEDIA_TAG)) }
                .filter { it["TYPE"] == "AUDIO" && it["URI"] != null }
                .map { attributes ->
                    val url = HlsMediaPlaylist.resolve(baseUrl, attributes.getValue("URI"))
                    HlsAudioRendition(url, ITAG.find(url)?.groupValues?.get(1), isDefault = attributes["DEFAULT"] == "YES")
                }
                .maxWithOrNull(compareBy<HlsAudioRendition> { it.isDefault }.thenBy { ITAG_PREFERENCE.indexOf(it.itag) })

        private const val MEDIA_TAG = "#EXT-X-MEDIA:"

        // 낮은 것부터. 목록에 없는 itag 는 -1 로 가장 뒤다.
        private val ITAG_PREFERENCE = listOf("233", "234")

        private val ITAG = Regex("/itag/(\\d+)")

        // 따옴표 값 안에는 쉼표가 올 수 있다(RFC 8216 4.2).
        private val ATTRIBUTE = Regex("([A-Z0-9-]+)=(\"[^\"]*\"|[^,]*)")

        private fun attributesOf(list: String): Map<String, String> =
            ATTRIBUTE.findAll(list).associate { it.groupValues[1] to it.groupValues[2].removeSurrounding("\"") }
    }
}
