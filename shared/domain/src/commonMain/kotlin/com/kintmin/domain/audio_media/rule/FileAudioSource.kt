package com.kintmin.domain.audio_media.rule

/**
 * 파일로 들어온 곡의 출처. 들어온 길(공유·PC·기기 등록)과 무관하게 내용이 같으면 같은 곡이라 한 모양만 쓴다.
 * 곡 상세에 그대로 보이고 백업·기기 이전에 실리는 값이다.
 */
object FileAudioSource {
    fun build(sha256Hex: String): String = "fileShare://sha256/$sha256Hex"
}
