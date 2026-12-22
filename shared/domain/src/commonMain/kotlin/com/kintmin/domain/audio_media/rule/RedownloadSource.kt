package com.kintmin.domain.audio_media.rule

import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.youtube.rule.YoutubeUrl

/**
 * 파일 없이 들어온 곡(백업 복원·기기 이전)을 출처에서 다시 받을 수 있는지. 다시 받는 것은 유튜브 받기와
 * 같은 일이라, 유튜브 받기가 없는 출시 버전에서는 출처가 유튜브여도 받지 않는다.
 */
object RedownloadSource {

    /** 다시 받을 수 있으면 유튜브 영상 ID 를 돌려준다. */
    fun videoIdOf(source: String): String? =
        if (EditionFeatures.YOUTUBE) YoutubeUrl.videoIdOf(source) else null

    fun isRedownloadable(source: String): Boolean = videoIdOf(source) != null
}
