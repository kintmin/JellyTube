package com.kintmin.data.remote.client.youtube.transfer

import com.kintmin.data.remote.client.youtube.extract.YoutubePlayerDataSource
import com.kintmin.data.remote.client.youtube.model.PlayableAudioDownloadDto
import com.kintmin.data.remote.client.youtube.model.YoutubeAudioSourceDto
import com.kintmin.data.remote.client.youtube.model.YoutubeDownloadDto
import com.kintmin.data.remote.client.youtube.model.withDefaults
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.youtube.YoutubeUrl
import com.kintmin.log.AppLog
import okio.Path.Companion.toPath

internal class InProcessYoutubeAudioDownloader(
    private val player: YoutubePlayerDataSource,
    private val transfer: InProcessAudioTransfer,
    private val appLog: AppLog,
) : YoutubeAudioDownloader {

    override suspend fun downloadYoutubeMedia(
        youtubeUrl: String,
        audioDownloadPath: String,
        isSecret: Boolean,
    ): Result<YoutubeDownloadDto> = suspendRunCatching {
        val source = download(youtubeUrl, audioDownloadPath, isSecret)
        source.toDownloadDto(fileNameWithExt = fileNameOf(audioDownloadPath, source)).withDefaults()
    }

    override suspend fun downloadPlayableAudio(
        youtubeUrl: String,
        audioDownloadPath: String,
    ): Result<PlayableAudioDownloadDto> = suspendRunCatching {
        val source = download(youtubeUrl, audioDownloadPath, isSecret = false)
        PlayableAudioDownloadDto(
            audioFileNameWithExt = fileNameOf(audioDownloadPath, source),
            duration = source.durationSeconds?.toString().orEmpty(),
        )
    }

    private suspend fun download(youtubeUrl: String, audioDownloadPath: String, isSecret: Boolean): YoutubeAudioSourceDto {
        val videoId = YoutubeUrl.videoIdOf(youtubeUrl) ?: error("Unsupported URL: $youtubeUrl")
        return withReextract { preferHls ->
            val source = player.extractAudioSource(videoId, preferHls).getOrThrow()
            appLog.sendYoutubeRouteLog(source, youtubeUrl, isSecret)
            transfer.transfer(source, "$audioDownloadPath.${source.fileExtension}".toPath())
            source
        }
    }
}

internal fun fileNameOf(audioDownloadPath: String, source: YoutubeAudioSourceDto): String =
    "${audioDownloadPath.substringAfterLast('/')}.${source.fileExtension}"

internal fun YoutubeAudioSourceDto.toDownloadDto(fileNameWithExt: String) = YoutubeDownloadDto(
    title = title.orEmpty(),
    thumbnailDownloadUrl = thumbnailUrl.orEmpty(),
    duration = durationSeconds?.toString().orEmpty(),
    uploader = uploader.orEmpty(),
    description = description.orEmpty(),
    audioFileNameWithExt = fileNameWithExt,
)
