package com.kintmin.data.repository_impl

import com.kintmin.data.engine.aac_encoder.AacEncoder
import com.kintmin.data.engine.melody_sound.MelodySoundOpener
import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.MelodyProjectDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDomain
import com.kintmin.data.local_db.mapper.toDomainOrNull
import com.kintmin.data.local_db.mapper.toSummary
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.clampText
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.melody_studio.model.EmptyMelody
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyMaterialMissing
import com.kintmin.domain.melody_studio.model.MelodyMaterialOutOfSpace
import com.kintmin.domain.melody_studio.model.MelodyMaterialShortened
import com.kintmin.domain.melody_studio.model.MelodyMaterialSource
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.melody_studio.rule.MelodyAudioSource
import com.kintmin.domain.melody_studio.rule.MelodyMixer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.uuid.Uuid

internal class MelodyProjectRepositoryImpl constructor(
    private val melodyProjectDao: MelodyProjectDao,
    private val audioMediaDao: AudioMediaDao,
    private val audioMediaFacade: AudioMediaFacade,
    private val fileManager: FileManager,
    private val aacEncoder: AacEncoder,
    private val melodySoundOpener: MelodySoundOpener,
) : MelodyProjectRepository {

    private val savingProjectIds = MutableStateFlow<Set<Int>>(emptySet())

    /** 복사했지만 아직 레이어로 열지 않은 음원. 어느 프로젝트도 가리키지 않아 정리가 고아로 본다. */
    private val importedCopies = MutableStateFlow(emptySet<String>())

    /** 열려 있는 복사본과 연 횟수. 레이어를 지웠어도 실행 취소로 돌아올 수 있다. */
    private val openCopies = MutableStateFlow(emptyMap<String, Int>())

    /** 복사가 끝나고 [importedCopies] 에 오르기 전에 정리가 지나가지 않게 한다. */
    private val copyMutex = Mutex()

    private val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val soundsMutex = Mutex()
    private val sounds = mutableMapOf<MelodyMaterial, SharedFlow<MelodySound>>()

    /** 악보를 해석하는 것이 쿼리보다 훨씬 오래 걸려, 목록을 먼저 내보내고 악보는 위에서부터 채운다. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeProjects(): Flow<List<MelodyProjectSummary>> = flow {
        // 플레이리스트만 바뀌어도 목록을 다시 읽는다. 해석한 것을 버리면 그때마다 그림이 비었다가 찬다.
        val scores = mutableMapOf<String, MelodyScore?>()
        emitAll(
            melodyProjectDao.getVisibleListFlow().transformLatest { entities ->
                scores.keys.retainAll(entities.map { it.scoreJson }.toSet())
                suspend fun emitSummaries() = emit(
                    entities
                        .filterNot { it.scoreJson in scores && scores[it.scoreJson] == null }
                        .map { it.toSummary(scores[it.scoreJson]) },
                )
                emitSummaries()
                entities.forEach { entity ->
                    if (entity.scoreJson !in scores) {
                        scores[entity.scoreJson] = MelodyScoreJson.decode(entity.scoreJson)
                        emitSummaries()
                    }
                }
            }
        )
    }.flowOn(Dispatchers.Default).conflate()

    override fun observeProject(projectId: Int): Flow<MelodyProject?> =
        melodyProjectDao.getByIdFlow(projectId).map { it?.toDomainOrNull() }.flowOn(Dispatchers.Default)

    override fun observeProjectIdByAudioMediaId(): Flow<Map<Int, Int>> =
        melodyProjectDao.getLinkedListFlow()
            .map { list -> list.associate { it.audioMediaId!! to it.id } }
            .distinctUntilChanged()

    override suspend fun createProject(name: String, score: MelodyScore): Result<Int> = suspendRunCatching {
        val now = now()
        melodyProjectDao.insert(
            MelodyProjectEntity(
                name = name,
                scoreJson = MelodyScoreJson.encode(score),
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

    override suspend fun deleteProject(projectId: Int): Result<Unit> = suspendRunCatching {
        melodyProjectDao.deleteById(projectId)
        // 실패해도 다음 정리가 치운다.
        deleteUnusedMaterials()
    }

    override suspend fun importMaterial(contentUri: String): Result<MelodyMaterial> = suspendRunCatching {
        // iOS 는 복사할 때 받은 파일을 옮기므로 이름을 먼저 읽는다.
        val title = fileManager.getAudioTitle(contentUri).getOrThrow()
        fileManager.resolveDeviceAudioUri(contentUri).getOrThrow()?.let { return@suspendRunCatching MelodyMaterial.DeviceAudio(it, title) }
        copyMutex.withLock {
            val fileName = fileManager.copyMelodyMaterial(contentUri).getOrThrow()
            importedCopies.update { it + fileName }
            MelodyMaterial.CopiedAudio(fileName, title)
        }
    }

    override suspend fun deleteUnusedMaterials(): Result<Int> = suspendRunCatching {
        copyMutex.withLock {
            // 읽지 못하는 프로젝트가 있으면 무엇을 가리키는지 알 수 없으므로 멈춘다.
            val used = melodyProjectDao.getAll()
                .flatMap { checkNotNull(it.toDomainOrNull()) { "프로젝트를 읽을 수 없습니다." }.score.copiedFileNames }
                .toSet() + importedCopies.value + openCopies.value.keys
            val unused = fileManager.listMelodyMaterialFullPaths().getOrThrow()
                .filterNot { fileManager.getFileNameWithExt(it).getOrThrow() in used }
            unused.forEach { fileManager.deleteFileAtFullPath(it).getOrThrow() }
            unused.size
        }
    }

    private val MelodyScore.copiedFileNames: Set<String>
        get() = materials.filterIsInstance<MelodyMaterial.CopiedAudio>().map { it.fileNameWithExt }.toSet()

    /** 화면과 곡 저장이 같은 음원을 열면 한 번만 푼다. */
    override fun openSound(material: MelodyMaterial): Flow<MelodySound> = flow {
        val sound = soundsMutex.withLock {
            // 끊긴 것은 이어받지 않고 다시 열어 본다. 그 사이 권한이나 파일이 돌아왔을 수 있다.
            sounds[material]?.takeUnless { it.replayCache.lastOrNull() == MelodySound.Disconnected }
                ?: soundOf(material).shareIn(
                    soundScope,
                    SharingStarted.WhileSubscribed(stopTimeoutMillis = HANDOVER_MS, replayExpirationMillis = 0),
                    replay = 1,
                ).also { sounds[material] = it }
        }
        if (material is MelodyMaterial.CopiedAudio) {
            holdingCopy(material.fileNameWithExt) { emitAll(sound) }
        } else {
            emitAll(sound)
        }
    }

    private suspend fun holdingCopy(fileName: String, block: suspend () -> Unit) {
        openCopies.update { it + (fileName to (it[fileName] ?: 0) + 1) }
        importedCopies.update { it - fileName }
        try {
            block()
        } finally {
            openCopies.update { opened ->
                val left = opened.getValue(fileName) - 1
                if (left > 0) opened + (fileName to left) else opened - fileName
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun soundOf(material: MelodyMaterial): Flow<MelodySound> =
        observeMaterialSource(material).map { it?.location }.distinctUntilChanged().transformLatest { location ->
            if (location == null) {
                emit(MelodySound.Disconnected)
            } else {
                emitAll(melodySoundOpener.open(location).catch { emit(MelodySound.Disconnected) })
            }
        }

    override fun observeMaterialSource(material: MelodyMaterial): Flow<MelodyMaterialSource?> = when (material) {
        is MelodyMaterial.AppAudio -> audioMediaDao.getAudioMediaWithSecretFlow(material.audioMediaId).map { found ->
            found?.takeUnless { it.isSecret }?.audioMedia?.toDomain(fileManager)?.getOrNull()
                ?.let { MelodyMaterialSource(it.name, it.playbackLocation) }
        }.distinctUntilChanged()

        is MelodyMaterial.DeviceAudio -> flowOf(MelodyMaterialSource(material.title, material.uri))
        is MelodyMaterial.CopiedAudio -> flowOf(
            fileManager.getMelodyMaterialFullPath(material.fileNameWithExt).getOrNull()?.let { MelodyMaterialSource(material.title, it) },
        )
    }

    /**
     * 음원을 모두 연 채로 [block] 을 돌린다. 하나라도 열 수 없으면 던진다.
     * 도는 사이 곡의 편집본이 바뀌면 옛 소리는 닫혀 실패하므로, 새 소리로 처음부터 다시 돌린다.
     */
    private suspend fun <T> withSounds(materials: Set<MelodyMaterial>, block: suspend ((MelodyMaterial) -> MelodyPcm?) -> T): T =
        coroutineScope {
            val holders = CoroutineScope(coroutineContext + Job(coroutineContext.job))
            try {
                val sounds = materials.associateWith { openSound(it).stateIn(holders) }
                var result: Result<T>
                do {
                    val pcms = sounds.mapValues { (_, sound) -> pcmOf(sound.first { it.isSettled }) }
                    result = suspendRunCatching { block(pcms::get) }
                } while (result.isFailure && isReplaced(sounds, pcms))
                result.getOrThrow()
            } finally {
                holders.cancel()
            }
        }

    /** 옛 소리가 닫히고 나서 바뀐 상태가 도착하기까지 잠깐 기다린다. */
    private suspend fun isReplaced(sounds: Map<MelodyMaterial, StateFlow<MelodySound>>, pcms: Map<MelodyMaterial, MelodyPcm>): Boolean {
        if (sounds.isEmpty()) return false
        val changes = sounds.map { (material, sound) -> sound.map { (it as? MelodySound.Playable)?.pcm !== pcms[material] } }
        return withTimeoutOrNull(REPLACE_WAIT_MS) { combine(changes) { it.any { changed -> changed } }.first { it } } ?: false
    }

    private val MelodySound.isSettled: Boolean get() = this !is MelodySound.Preparing && (this !is MelodySound.Playable || isComplete)

    private fun pcmOf(sound: MelodySound): MelodyPcm = when (sound) {
        is MelodySound.Playable -> sound.pcm
        MelodySound.OutOfSpace -> throw MelodyMaterialOutOfSpace()
        MelodySound.Disconnected, MelodySound.Preparing -> throw MelodyMaterialMissing()
    }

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

        return withSounds(score.materials) { pcmOf ->
            val isShortened = score.layers.filterIsInstance<MelodyAudioLayer>()
                .any { !it.isMuted && it.exceeds(pcmOf(it.material)!!.durationMs) }
            if (isShortened) throw MelodyMaterialShortened()
            val mixer = MelodyMixer(score.layers, score.bpm.toDouble(), SAMPLE_RATE, pcmOf)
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
            rendered
        }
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

        /** 화면을 닫고 저장 작업이 시작하는 사이에 풀어 둔 음원을 버리지 않는다. */
        const val HANDOVER_MS = 5_000L
        const val REPLACE_WAIT_MS = 1_000L
    }
}
