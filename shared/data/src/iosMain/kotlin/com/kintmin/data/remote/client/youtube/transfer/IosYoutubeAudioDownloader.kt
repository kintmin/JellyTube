package com.kintmin.data.remote.client.youtube.transfer

import com.kintmin.data.bridge.IosYoutubeTransferBridge
import com.kintmin.data.bridge.IosYoutubeTransferCallback
import com.kintmin.data.bridge.IosYoutubeTransferRequest
import com.kintmin.data.remote.client.youtube.extract.YoutubePlayerDataSource
import com.kintmin.data.remote.client.youtube.model.PlayableAudioDownloadDto
import com.kintmin.data.remote.client.youtube.model.YoutubeAudioSourceDto
import com.kintmin.data.remote.client.youtube.model.YoutubeDownloadDto
import com.kintmin.data.remote.client.youtube.model.withDefaults
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.youtube.YoutubeUrl
import com.kintmin.log.AppLog
import kotlinx.coroutines.CompletableDeferred

/** 곡 받기는 background 전송으로, 데이터 이전의 다시 받기는 앱 안에서 받는다. */
internal class IosYoutubeAudioDownloader(
    private val player: YoutubePlayerDataSource,
    private val bridge: IosYoutubeTransferBridge,
    private val inProcess: InProcessYoutubeAudioDownloader,
    private val appLog: AppLog,
) : YoutubeAudioDownloader {

    override suspend fun downloadYoutubeMedia(
        youtubeUrl: String,
        audioDownloadPath: String,
        isSecret: Boolean,
    ): Result<YoutubeDownloadDto> = suspendRunCatching {
        bridge.consumeCompleted(youtubeUrl)?.let { return@suspendRunCatching it.withDefaults() }

        val videoId = YoutubeUrl.videoIdOf(youtubeUrl) ?: error("Unsupported URL: $youtubeUrl")
        withReextract { preferHls ->
            val (result, finished) = startTransfer(videoId, preferHls, youtubeUrl, audioDownloadPath, isSecret)
            // 취소돼도 전송은 OS 가 끝까지 한다. 다음에 같은 주소를 받으면 consumeCompleted 가 그 결과를 준다.
            finished.await()
            result
        }.withDefaults()
    }

    override suspend fun downloadPlayableAudio(
        youtubeUrl: String,
        audioDownloadPath: String,
    ): Result<PlayableAudioDownloadDto> = inProcess.downloadPlayableAudio(youtubeUrl, audioDownloadPath)

    private suspend fun startTransfer(
        videoId: String,
        preferHls: Boolean,
        youtubeUrl: String,
        audioDownloadPath: String,
        isSecret: Boolean,
    ): Pair<YoutubeDownloadDto, CompletableDeferred<Unit>> {
        bridge.beginExtraction()
        try {
            val source = player.extractAudioSource(videoId, preferHls).getOrThrow()
            appLog.sendYoutubeRouteLog(source, youtubeUrl, isSecret)
            val result = source.toDownloadDto(fileNameWithExt = fileNameOf(audioDownloadPath, source))
            val finished = CompletableDeferred<Unit>()
            bridge.startTransfer(source.toRequest(youtubeUrl, audioDownloadPath, result, isSecret), finished.asCallback())
            return result to finished
        } finally {
            bridge.endExtraction()
        }
    }
}

private fun YoutubeAudioSourceDto.toRequest(
    youtubeUrl: String,
    audioDownloadPath: String,
    result: YoutubeDownloadDto,
    isSecret: Boolean,
) = IosYoutubeTransferRequest(
    sourceUrl = youtubeUrl,
    url = url,
    headers = httpHeaders,
    totalBytes = fileSize,
    segmentUrls = hlsSegmentUrls,
    destinationPath = "$audioDownloadPath.$fileExtension",
    result = result,
    isSecret = isSecret,
)

private fun CompletableDeferred<Unit>.asCallback() = object : IosYoutubeTransferCallback {
    override fun onSuccess() {
        complete(Unit)
    }

    override fun onRejected(statusCode: Int) {
        completeExceptionally(TransferRejectedException(statusCode))
    }

    override fun onFailure(message: String) {
        completeExceptionally(Exception(message))
    }
}
