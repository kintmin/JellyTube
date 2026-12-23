package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_edit.model.AudioEditAlreadySaving
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.melody_studio.model.MelodyAudioMediaMissing
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import kotlinx.coroutines.flow.first

/** [newMediaName] 이 없으면 원래 곡의 소리를 바꾸고, 있으면 그 이름의 새 곡을 다운로드 설정대로 담는다. */
class SaveMelodyProjectUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
    private val audioEditRepository: AudioEditRepository,
    private val fetchShouldInsertAtTopOnDownloadFlowUseCase: FetchShouldInsertAtTopOnDownloadFlowUseCase,
    private val fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
) {
    suspend operator fun invoke(projectId: Int, newMediaName: String?): Result<AudioMedia> {
        // 앱이 내려갔다 다시 시작한 저장에는 화면이 걸어 둔 예약이 없다.
        melodyProjectRepository.reserveSaving(projectId)
        try {
            return if (newMediaName == null) replace(projectId) else saveAsNew(projectId, newMediaName.trim())
        } finally {
            melodyProjectRepository.releaseSaving(projectId)
        }
    }

    private suspend fun saveAsNew(projectId: Int, name: String): Result<AudioMedia> =
        melodyProjectRepository.saveAsNewAudioMedia(
            projectId = projectId,
            name = name,
            playlistIdOnDownload = fetchDownloadTargetPlaylistsFlowUseCase().first().targetId,
            shouldInsertAtTopOnDownload = fetchShouldInsertAtTopOnDownloadFlowUseCase().first(),
        )

    private suspend fun replace(projectId: Int): Result<AudioMedia> {
        val audioMediaId = melodyProjectRepository.observeProject(projectId).first()?.audioMediaId
            ?: return Result.failure(MelodyAudioMediaMissing())
        // 같은 곡의 편집본 저장이 나중에 끝나면 옛 소리로 만든 편집본이 새 소리를 가린다.
        if (!audioEditRepository.reserveSaving(audioMediaId)) return Result.failure(AudioEditAlreadySaving())
        try {
            return melodyProjectRepository.replaceAudioMedia(projectId, audioMediaId)
        } finally {
            audioEditRepository.releaseSaving(audioMediaId)
        }
    }
}
