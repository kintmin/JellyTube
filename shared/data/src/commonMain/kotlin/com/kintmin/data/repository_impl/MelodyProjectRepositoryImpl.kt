package com.kintmin.data.repository_impl

import com.kintmin.data.engine.aac_encoder.AacEncoder
import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.MelodyProjectDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDomain
import com.kintmin.data.local_db.mapper.toDomainOrNull
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.clampText
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.melody_studio.model.EmptyMelody
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.melody_studio.rule.MelodyAudioSource
import com.kintmin.domain.melody_studio.rule.MelodyMixer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.uuid.Uuid

internal class MelodyProjectRepositoryImpl constructor(
    private val melodyProjectDao: MelodyProjectDao,
    private val audioMediaDao: AudioMediaDao,
    private val audioMediaFacade: AudioMediaFacade,
    private val fileManager: FileManager,
    private val aacEncoder: AacEncoder,
) : MelodyProjectRepository {

    private val savingProjectIds = MutableStateFlow<Set<Int>>(emptySet())

    override fun observeUnfinishedProjects(): Flow<List<MelodyProject>> =
        melodyProjectDao.getUnfinishedListFlow()
            .map { list -> list.mapNotNull { it.toDomainOrNull() } }
            .flowOn(Dispatchers.Default)

    override fun observeProject(projectId: Int): Flow<MelodyProject?> =
        melodyProjectDao.getByIdFlow(projectId).map { it?.toDomainOrNull() }.flowOn(Dispatchers.Default)

    override fun observeProjectIdByAudioMediaId(): Flow<Map<Int, Int>> =
        melodyProjectDao.getLinkedListFlow()
            .map { list -> list.associate { it.audioMediaId!! to it.id } }
            .distinctUntilChanged()

    override suspend fun createProject(name: String): Result<Int> = suspendRunCatching {
        val now = now()
        melodyProjectDao.insert(
            MelodyProjectEntity(
                name = name,
                scoreJson = MelodyScoreJson.encode(MelodyScore()),
                createdTime = now,
                changedTime = now,
            )
        ).toInt()
    }

    override suspend fun updateScore(projectId: Int, score: MelodyScore): Result<Unit> =
        withContext(Dispatchers.IO) {
            suspendRunCatching { melodyProjectDao.updateScore(projectId, MelodyScoreJson.encode(score), now()) }
        }

    override suspend fun updateName(projectId: Int, name: String): Result<Unit> =
        suspendRunCatching { melodyProjectDao.updateName(projectId, name, now()) }

    override suspend fun deleteProject(projectId: Int): Result<Unit> =
        suspendRunCatching { melodyProjectDao.deleteById(projectId) }

    override fun observeSavingProjectIds(): Flow<Set<Int>> = savingProjectIds.asStateFlow()

    override fun reserveSaving(projectId: Int): Boolean =
        projectId !in savingProjectIds.getAndUpdate { it + projectId }

    override fun releaseSaving(projectId: Int) {
        savingProjectIds.update { it - projectId }
    }

    override suspend fun saveAsNewAudioMedia(
        projectId: Int,
        name: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AudioMedia> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val rendered = render(projectId)
            val entity = AudioMediaEntity(
                source = MelodyAudioSource.build(rendered.uniqueId),
                name = name,
                artist = "",
                description = "",
                rawAudioDurationSeconds = rendered.durationSeconds,
                audioFileNameWithExt = rendered.fileNameWithExt,
            ).clampText()
            val added = connect(rendered) {
                audioMediaFacade.addMelodyAudioMedia(
                    projectId = projectId,
                    savedTime = rendered.readTime,
                    newAudioMedia = entity,
                    requestedPlaylistId = playlistIdOnDownload,
                    shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
                )
            }
            entity.copy(id = added.audioMediaId).toDomain(fileManager).getOrThrow()
        }
    }

    override suspend fun replaceAudioMedia(projectId: Int, audioMediaId: Int): Result<AudioMedia> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val rendered = render(projectId)
                val previous = connect(rendered) {
                    audioMediaFacade.replaceMelodyAudio(
                        projectId = projectId,
                        savedTime = rendered.readTime,
                        audioMediaId = audioMediaId,
                        audioFileNameWithExt = rendered.fileNameWithExt,
                        audioDurationSeconds = rendered.durationSeconds,
                    )
                }
                // 커밋 뒤에 지운다. 실패해도 고아 파일 정리가 나중에 치운다.
                listOfNotNull(previous.audioFileNameWithExt, previous.editedAudioFileNameWithExt).forEach { deleteAudioFile(it) }
                audioMediaDao.getDataById(audioMediaId).toDomain(fileManager).getOrThrow()
            }
        }

    private class Rendered(val uniqueId: String, val readTime: Long, val durationSeconds: Long) {
        val fileNameWithExt = "$uniqueId.$AUDIO_EXT"
    }

    private suspend fun render(projectId: Int): Rendered {
        // 악보를 읽기 전의 시각이어야 렌더하는 사이 고친 것이 저장된 것으로 보이지 않는다.
        val readTime = now()
        val score = checkNotNull(melodyProjectDao.getById(projectId)?.toDomainOrNull()) { "프로젝트를 읽을 수 없습니다." }.score
        if (score.isSilent) throw EmptyMelody()

        val mixer = MelodyMixer(score.layers, score.bpm.toDouble(), SAMPLE_RATE)
        val rendered = Rendered(
            uniqueId = Uuid.random().toString(),
            readTime = readTime,
            durationSeconds = mixer.lengthFrames / SAMPLE_RATE,
        )
        aacEncoder.encode(
            outputFileFullPath = fileManager.getAudioFileFullPath(rendered.fileNameWithExt).getOrThrow(),
            sampleRate = SAMPLE_RATE,
            frameCount = mixer.lengthFrames,
            render = mixer::render,
        ).getOrThrow()
        return rendered
    }

    /** DB 에 잇지 못한 파일은 아무도 참조하지 않으므로 바로 지운다. */
    private suspend fun <T> connect(rendered: Rendered, block: suspend () -> T): T =
        suspendRunCatching { block() }
            .onFailure { deleteAudioFile(rendered.fileNameWithExt) }
            .getOrThrow()

    private suspend fun deleteAudioFile(fileNameWithExt: String) {
        fileManager.getAudioFileFullPath(fileNameWithExt).onSuccess { fileManager.deleteFileAtFullPath(it) }
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val AUDIO_EXT = "m4a"
        const val SAMPLE_RATE = 48_000
    }
}
