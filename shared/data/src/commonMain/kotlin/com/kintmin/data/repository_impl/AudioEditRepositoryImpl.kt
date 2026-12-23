package com.kintmin.data.repository_impl

import com.kintmin.data.engine.audio_editor.AudioEditor
import com.kintmin.data.local_db.dao.AudioEditProjectDao
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toAudioEditTimelineOrNull
import com.kintmin.data.local_db.mapper.toAudioFile
import com.kintmin.data.local_db.mapper.toDomain
import com.kintmin.data.local_db.mapper.toTimelineJson
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.clampText
import com.kintmin.data.local_db.model.displayImageFileNameWithExt
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_edit.model.AudioEditAlreadySaving
import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.audio_edit.model.EditedAudioSource
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.common.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

internal class AudioEditRepositoryImpl constructor(
    private val audioMediaFacade: AudioMediaFacade,
    private val audioMediaDao: AudioMediaDao,
    private val audioEditProjectDao: AudioEditProjectDao,
    private val fileManager: FileManager,
    private val audioEditor: AudioEditor,
) : AudioEditRepository {

    private companion object {

        /** 편집본 컨테이너는 항상 MP4(m4a)다. 렌더 출력 포맷이 AAC/MP4로 고정되어 있다. */
        const val EDITED_AUDIO_EXT = "m4a"
    }

    private val savingAudioMediaIds = MutableStateFlow<Set<Int>>(emptySet())

    override fun observeSavingAudioMediaIds(): Flow<Set<Int>> = savingAudioMediaIds.asStateFlow()

    /** 작업이 시작되기 전에도 중복 저장과 되돌리기를 막으려고, 저장을 맡기기 전에 미리 표시한다. */
    override fun reserveSaving(audioMediaId: Int): Boolean {
        val before = savingAudioMediaIds.getAndUpdate { it + audioMediaId }
        return audioMediaId !in before
    }

    override fun releaseSaving(audioMediaId: Int) {
        savingAudioMediaIds.update { it - audioMediaId }
    }

    override suspend fun measureAudioDurationMs(audioFileFullPath: String): Result<Long> =
        audioEditor.measureDurationMs(audioFileFullPath)

    override fun extractWaveform(
        audioFileFullPath: String,
        bucketCount: Int,
    ): Flow<AudioWaveform> = audioEditor.extractWaveform(
        audioFileFullPath = audioFileFullPath,
        bucketCount = bucketCount,
    )

    override suspend fun fetchEditTimeline(audioMediaId: Int): Result<AudioEditTimeline?> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                audioEditProjectDao.getByAudioMediaId(audioMediaId)?.timelineJson
                    ?.let { it.toAudioEditTimelineOrNull() ?: error("편집 상태를 읽을 수 없습니다.") }
            }
        }

    override suspend fun saveEditTimeline(audioMediaId: Int, timeline: AudioEditTimeline): Result<Unit> {
        // 저장이 끝나면 그 편집 상태가 이것을 덮는다
        if (audioMediaId in savingAudioMediaIds.value) return Result.failure(AudioEditAlreadySaving())
        return withContext(Dispatchers.IO) {
            suspendRunCatching { audioMediaFacade.saveAudioEditTimeline(audioMediaId, timeline.toTimelineJson()) }
        }
    }

    override suspend fun applyEditedAudio(
        audioMediaId: Int,
        timeline: AudioEditTimeline,
    ): Result<AudioMedia> = applyEditedAudioInternal(audioMediaId, timeline)

    private suspend fun applyEditedAudioInternal(
        audioMediaId: Int,
        timeline: AudioEditTimeline,
    ): Result<AudioMedia> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val entity = audioMediaDao.getDataById(audioMediaId)
            val sourceFileFullPath = entity.toAudioFile(fileManager).location

            val editedFileNameWithExt = "${Uuid.random()}.$EDITED_AUDIO_EXT"
            val editedFileFullPath = fileManager
                .getAudioFileFullPath(fileNameWithExt = editedFileNameWithExt)
                .getOrThrow()

            val editedDurationMs = audioEditor.render(
                sourceFileFullPath = sourceFileFullPath,
                parts = timeline.toParts(),
                outputFileFullPath = editedFileFullPath,
            ).getOrThrow()

            suspendRunCatching {
                audioMediaFacade.applyEditedAudio(
                    audioMediaId = audioMediaId,
                    sourceAudioFileNameWithExt = entity.audioFileNameWithExt,
                    editedAudioFileNameWithExt = editedFileNameWithExt,
                    editedAudioDurationSeconds = editedDurationMs / 1000,
                    timelineJson = timeline.toTimelineJson(),
                )
            }.onFailure {
                // DB 연결에 실패한 편집본 파일은 아무도 참조하지 않으므로 바로 지운다
                fileManager.deleteFileAtFullPath(editedFileFullPath)
            }.getOrThrow()

            // DB가 진원지다. 커밋된 뒤에 이전 편집본 파일을 정리한다.
            entity.editedAudioFileNameWithExt?.let { previousFileNameWithExt ->
                deleteAudioFileSafely(previousFileNameWithExt)
            }

            audioMediaDao.getDataById(audioMediaId).toDomain(fileManager).getOrThrow()
        }
    }

    override suspend fun revertEditedAudio(audioMediaId: Int): Result<AudioMedia> {
        // 저장이 끝나면 편집본이 다시 연결되므로, 저장 중 되돌리기는 결과가 뒤엉킨다
        if (audioMediaId in savingAudioMediaIds.value) return Result.failure(AudioEditAlreadySaving())
        return revertEditedAudioInternal(audioMediaId)
    }

    private suspend fun revertEditedAudioInternal(audioMediaId: Int): Result<AudioMedia> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val editedFileNameWithExt = audioMediaDao
                    .getDataById(audioMediaId)
                    .editedAudioFileNameWithExt

                audioMediaFacade.clearEditedAudio(audioMediaId = audioMediaId)

                // 커밋 후 파일 정리. 실패해도 고아 파일 정리가 나중에 치운다.
                editedFileNameWithExt?.let { deleteAudioFileSafely(it) }

                audioMediaDao.getDataById(audioMediaId).toDomain(fileManager).getOrThrow()
            }
        }

    override suspend fun saveEditedAudioAsNewMedia(
        audioMediaId: Int,
        parts: List<AudioEditPart>,
        name: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AudioMedia> = saveEditedAudioAsNewMediaInternal(
        audioMediaId = audioMediaId,
        parts = parts,
        name = name,
        playlistIdOnDownload = playlistIdOnDownload,
        shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
    )

    private suspend fun saveEditedAudioAsNewMediaInternal(
        audioMediaId: Int,
        parts: List<AudioEditPart>,
        name: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AudioMedia> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val originEntity = audioMediaDao.getDataById(audioMediaId)
            val sourceFileFullPath = originEntity.toAudioFile(fileManager).location

            val newFileName = Uuid.random().toString()
            val newFileNameWithExt = "$newFileName.$EDITED_AUDIO_EXT"
            val newFileFullPath = fileManager
                .getAudioFileFullPath(fileNameWithExt = newFileNameWithExt)
                .getOrThrow()

            val durationMs = audioEditor.render(
                sourceFileFullPath = sourceFileFullPath,
                parts = parts,
                outputFileFullPath = newFileFullPath,
            ).getOrThrow()

            // 썸네일은 파일을 복사해서 물려준다. 파일명을 공유하면 한쪽을 지울 때 다른 쪽 썸네일이 사라진다.
            // 물려주는 것은 화면에서 보던 썸네일이고, 새 음원에게는 그것이 정본이다.
            val newImageFileNameWithExt = originEntity.displayImageFileNameWithExt?.let { originImage ->
                fileManager.copyImageFile(
                    sourceFileNameWithExt = originImage,
                    targetFileName = newFileName,
                ).getOrNull()?.let { ext -> "$newFileName.$ext" }
            }

            val entity = AudioMediaEntity(
                source = EditedAudioSource.build(
                    uniqueId = newFileName,
                    originSource = originEntity.source,
                ),
                name = name,
                artist = originEntity.artist,
                description = originEntity.description,
                rawAudioDurationSeconds = durationMs / 1000,
                audioFileNameWithExt = newFileNameWithExt,
                imageFileNameWithExt = newImageFileNameWithExt,
                // 가사는 길이가 달라져 맞지 않으므로 가져오지 않는다
                lyricFileNameWithExt = null,
                tjKaraokeNumber = originEntity.tjKaraokeNumber,
            ).clampText()

            val added = suspendRunCatching {
                audioMediaFacade.addNewAudioMedia(
                    newAudioMedia = entity,
                    requestedPlaylistId = playlistIdOnDownload,
                    shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
                )
            }.onFailure {
                // 등록되지 않은 파일은 아무도 참조하지 않으므로 바로 지운다
                fileManager.deleteFileAtFullPath(newFileFullPath)
                newImageFileNameWithExt?.let { deleteImageFileSafely(it) }
            }.getOrThrow()

            entity.copy(id = added.audioMediaId).toDomain(fileManager).getOrThrow()
        }
    }

    private suspend fun deleteImageFileSafely(fileNameWithExt: String) {
        fileManager.getImageFileFullPath(fileNameWithExt).onSuccess { fileFullPath ->
            fileManager.deleteFileAtFullPath(fileFullPath)
        }
    }

    private suspend fun deleteAudioFileSafely(fileNameWithExt: String) {
        fileManager.getAudioFileFullPath(fileNameWithExt).onSuccess { fileFullPath ->
            fileManager.deleteFileAtFullPath(fileFullPath)
        }
    }
}
