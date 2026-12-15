package com.kintmin.data.remote.client.youtube.transfer

import com.kintmin.data.remote.client.youtube.model.PlayableAudioDownloadDto
import com.kintmin.data.remote.client.youtube.model.YoutubeDownloadDto

/** 받은 파일은 `audioDownloadPath.<확장자>` 에 놓인다. 전송 주체가 플랫폼마다 달라 구현이 갈린다. */
internal interface YoutubeAudioDownloader {
    /** [isSecret] 이면 구현이 남기는 로그에서 주소를 가린다. */
    suspend fun downloadYoutubeMedia(
        youtubeUrl: String,
        audioDownloadPath: String,
        isSecret: Boolean,
    ): Result<YoutubeDownloadDto>

    /** 앱 프로세스 안에서 받는다. 데이터 이전처럼 앱이 떠 있는 동안 쓰는 경로다. */
    suspend fun downloadPlayableAudio(
        youtubeUrl: String,
        audioDownloadPath: String,
    ): Result<PlayableAudioDownloadDto>
}
