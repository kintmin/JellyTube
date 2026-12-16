package com.kintmin.domain.audio_media.rule

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.youtube.rule.YoutubeUrl
import kotlinx.coroutines.flow.first

/**
 * 두 음원이 같은 곡인지 가르는 키. 저장된 source 는 받은 주소 그대로라 같은 영상도 호스트와
 * 꼬리가 다르다. 저장값은 바꾸지 않고 비교할 때만 쓴다.
 */
object SourceKey {

    fun of(source: String): String =
        YoutubeUrl.videoIdOf(source)?.let { "youtube:$it" } ?: source
}

/** [source] 와 같은 곡. 주소 문자열이 아니라 [SourceKey] 로 가린다. */
suspend fun AudioMediaRepository.findSameSong(source: String): AudioMedia? {
    val key = SourceKey.of(source)
    return getAudioMediaListFlow().first().firstOrNull { SourceKey.of(it.source) == key }
}
