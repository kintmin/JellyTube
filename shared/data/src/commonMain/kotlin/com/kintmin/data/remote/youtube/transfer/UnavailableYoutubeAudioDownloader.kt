package com.kintmin.data.remote.youtube.transfer

/** 유튜브를 덜어낸 출시 버전의 자리. 곡 저장소가 생성자로 받으므로 없으면 DI 가 터진다. 진입점이 닫혀 있어 불리지 않는다. */
internal object UnavailableYoutubeAudioDownloader : YoutubeAudioDownloader {
    override suspend fun downloadYoutubeMedia(
        youtubeUrl: String,
        audioDownloadPath: String,
        isSecret: Boolean,
    ): Result<YoutubeDownloadDto> = Result.failure(UnsupportedOperationException())

    override suspend fun downloadPlayableAudio(
        youtubeUrl: String,
        audioDownloadPath: String,
    ): Result<PlayableAudioDownloadDto> = Result.failure(UnsupportedOperationException())
}
