package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.ImportedAudioMediaResult
import com.kintmin.domain.audio_media.model.UploadedAudioFile
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import kotlinx.coroutines.flow.first

class ImportUploadedAudioMediaUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val fetchShouldInsertAtTopOnDownloadFlowUseCase: FetchShouldInsertAtTopOnDownloadFlowUseCase,
    private val fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
) {
    suspend operator fun invoke(uploads: List<UploadedAudioFile>): List<Result<ImportedAudioMediaResult>> {
        val shouldInsertAtTop = fetchShouldInsertAtTopOnDownloadFlowUseCase().first()
        val playlistId = fetchDownloadTargetPlaylistsFlowUseCase().first().targetId

        val insertionOrder = if (shouldInsertAtTop) uploads.indices.reversed() else uploads.indices
        val resultByIndex = insertionOrder.associateWith { index ->
            val upload = uploads[index]
            audioMediaRepository.importUploadedAudio(
                uploadedFileFullPath = upload.fileFullPath,
                originalFileName = upload.originalFileName,
                playlistIdOnDownload = playlistId,
                shouldInsertAtTopOnDownload = shouldInsertAtTop,
            ).map { added ->
                ImportedAudioMediaResult(
                    audioMedia = added.audioMedia,
                    playlistIdOnDownload = added.resolvedPlaylistIdOnDownload,
                )
            }
        }
        return uploads.indices.map(resultByIndex::getValue)
    }
}
