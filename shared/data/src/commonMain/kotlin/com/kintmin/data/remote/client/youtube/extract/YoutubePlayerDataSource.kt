package com.kintmin.data.remote.client.youtube.extract

import com.kintmin.data.remote.client.youtube.model.YoutubeAudioSourceDto

interface YoutubePlayerDataSource {
    /** 받지 않고 음원 주소와 메타데이터만 돌려준다. 실패 문구에는 클라이언트마다 유튜브가 준 사유가 담긴다. */
    suspend fun extractAudioSource(videoId: String, preferHls: Boolean = false): Result<YoutubeAudioSourceDto>
}
