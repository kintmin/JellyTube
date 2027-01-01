package com.kintmin.data.local_db.dao_facade

import androidx.room.deferredTransaction
import androidx.room.immediateTransaction
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.dao.AudioEditProjectDao
import com.kintmin.data.local_db.dao.EarTrainingRecordDao
import com.kintmin.data.local_db.dao.KaraokePitchDao
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.CustomPracticeDao
import com.kintmin.data.local_db.dao.ListenEventDao
import com.kintmin.data.local_db.dao.MelodyProjectDao
import com.kintmin.data.local_db.dao.PlaylistDao
import com.kintmin.data.local_db.dao.PlaylistTrackDao
import com.kintmin.data.local_db.dao.StepDao
import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.mapper.toMigration
import com.kintmin.data.local_db.mapper.toMigrationOrNull
import com.kintmin.data.local_db.mapper.toThumbnailImageFileNames
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AudioEditProjectEntity
import com.kintmin.data.local_db.model.CustomPracticeEntity
import com.kintmin.data.local_db.model.EarnedBadgeEntity
import com.kintmin.data.local_db.model.KaraokePitchEntity
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.AudioMediaThumbnailEditEntity
import com.kintmin.data.local_db.model.PlaylistThumbnailEditEntity
import com.kintmin.data.local_db.model.displayImageFileNameWithExt
import com.kintmin.data.local_db.model.clampText
import com.kintmin.data.local_db.model.ListenEventEntity
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.PassedTrainingEntity
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_db.model.PlaylistTrackEntity
import com.kintmin.data.local_db.model.StepEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationRef
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.rule.MelodyAudioSource
import com.kintmin.domain.playlist.model.PlaylistType
import kotlin.time.Clock

class AudioMediaFacade constructor(
    private val db: JellyTubeDatabase,
    private val audioMediaDao: AudioMediaDao,
    private val playlistDao: PlaylistDao,
    private val playlistTrackDao: PlaylistTrackDao,
    private val audioEditProjectDao: AudioEditProjectDao,
    private val thumbnailEditProjectDao: ThumbnailEditProjectDao,
    private val stepDao: StepDao,
    private val karaokePitchDao: KaraokePitchDao,
    private val listenEventDao: ListenEventDao,
    private val melodyProjectDao: MelodyProjectDao,
    private val earTrainingRecordDao: EarTrainingRecordDao,
    private val customPracticeDao: CustomPracticeDao,
) {

    /** 여러 테이블을 한 읽기 트랜잭션에서 읽는다. 따로 읽으면 사이에 끼어든 쓰기로 소속이 없는 곡을 가리킬 수 있다. */
    suspend fun fetchMigrationSnapshot(): MigrationSnapshot {
        return db.useReaderConnection { transactor ->
            transactor.deferredTransaction {
                MigrationSnapshot(
                    audioMedias = audioMediaDao.getAll().map { it.toMigration() },
                    playlists = playlistDao.getAll().map { it.toMigration() },
                    tracks = playlistTrackDao.getAll().map { it.toMigration() },
                    editProjects = audioEditProjectDao.getAll().map { it.toMigration() },
                    karaokePitches = karaokePitchDao.getAll().map { it.toMigration() },
                    steps = stepDao.getAll().map { it.toMigration() },
                    listenEvents = listenEventDao.getAll().map { it.toMigration() },
                    answeredQuestions = earTrainingRecordDao.getAllAnsweredQuestions().map { it.toMigration() },
                    passedTrainings = earTrainingRecordDao.getAllPassedTrainings().map { it.toMigration() },
                    earnedBadges = earTrainingRecordDao.getAllEarnedBadges().map { it.toMigration() },
                    customPractices = customPracticeDao.getAll().map { it.toMigration() },
                    melodyProjects = melodyProjectDao.getAll().mapNotNull { it.toMigrationOrNull() },
                    audioMediaThumbnailEdits = thumbnailEditProjectDao.getAllForAudioMedia().map {
                        MigrationThumbnailEdit(
                            targetId = it.audioMediaId,
                            documentJson = it.documentJson,
                            imageFileNames = it.documentJson.toThumbnailImageFileNames(),
                        )
                    },
                    playlistThumbnailEdits = thumbnailEditProjectDao.getAllForPlaylist().map {
                        MigrationThumbnailEdit(
                            targetId = it.playlistId,
                            documentJson = it.documentJson,
                            imageFileNames = it.documentJson.toThumbnailImageFileNames(),
                        )
                    },
                )
            }
        }
    }

    /**
     * 새 행은 여기서 새 id 를 받는다. 소속은 기존 추가 경로로 붙여 곡 수·재생시간·대표 이미지를 맞춘다.
     * 새로 만든 플레이리스트의 보내는 쪽 id → 새 id 를 돌려준다.
     */
    suspend fun applyMigrationPlan(plan: MigrationPlan): Map<Int, Int> {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val now = Clock.System.now().toEpochMilliseconds()
                val editProjectAudioIds = plan.editProjects.map { it.audioMediaId }.toSet()
                val thumbnailEditAudioIds = plan.audioMediaThumbnailEdits.map { it.targetId }.toSet()
                val audioIdBySourceId = plan.newAudioMedias.associate { audio ->
                    audio.id to audioMediaDao.insertAudioMedia(
                        AudioMediaEntity(
                            source = audio.source,
                            name = audio.name,
                            artist = audio.artist,
                            description = audio.description,
                            rawAudioDurationSeconds = audio.rawAudioDurationSeconds,
                            audioFileNameWithExt = audio.appAudioFile?.name,
                            deviceAudioUri = (audio.audioFile as? MigrationAudioFile.Device)?.uri,
                            deviceAudioSha256 = (audio.audioFile as? MigrationAudioFile.Device)?.sha256,
                            imageFileNameWithExt = audio.imageFileName,
                            lyricFileNameWithExt = audio.lyricFileName,
                            tjKaraokeNumber = audio.tjKaraokeNumber,
                            editedAudioFileNameWithExt = audio.editedAudioFileName,
                            editedAudioDurationSeconds = audio.editedAudioDurationSeconds,
                            rawCreatedTime = if (plan.keepsOriginalTime) audio.createdTimeMillis else now,
                            // 복원·이전에서 파일이 빠지면 이름만 비워져 온다. 시각은 파일과 같이 간다.
                            lyricsEditedTime = audio.lyricsEditedTimeMillis
                                .takeIf { plan.keepsOriginalTime && audio.lyricFileName != null },
                            audioEditedTime = audio.audioEditedTimeMillis
                                .takeIf {
                                    plan.keepsOriginalTime &&
                                        (audio.editedAudioFileName != null || audio.id in editProjectAudioIds)
                                },
                            thumbnailEditedTime = audio.thumbnailEditedTimeMillis
                                .takeIf { plan.keepsOriginalTime && audio.id in thumbnailEditAudioIds },
                        ).clampText()
                    ).toInt()
                }

                var nextSequence = playlistDao.getMaxSequence() + 1
                val playlistIdBySourceId = plan.newPlaylists.associate { playlist ->
                    playlist.id to playlistDao.insertPlaylist(
                        PlaylistEntity(
                            name = playlist.name,
                            description = playlist.description,
                            audioMediaCount = 0,
                            rawPlayTimeDuration = 0,
                            rawCreatedTime = if (plan.keepsOriginalTime) playlist.createdTimeMillis else now,
                            imageFileNameWithExt = playlist.customImageFileName,
                            isCustomImage = playlist.customImageFileName != null,
                            sequence = nextSequence++,
                            type = playlist.type.name,
                        ).clampText()
                    ).toInt()
                }

                fun MigrationRef.resolve(idBySourceId: Map<Int, Int>) = when (this) {
                    is MigrationRef.Existing -> id
                    is MigrationRef.Incoming -> idBySourceId.getValue(sourceId)
                }

                val addedAudioMediaIds = mutableSetOf<Int>()
                plan.trackAdditions.forEach { addition ->
                    val playlistId = addition.playlist.resolve(playlistIdBySourceId)
                    val resolvedIdList = addition.audioMedias.map { it.resolve(audioIdBySourceId) }
                    addedAudioMediaIds += resolvedIdList
                    // 계획은 곡을 다시 받기 전의 상태로 세운다. 그 사이 담긴 곡을 또 넘기면 집계가 두 번 더해진다.
                    val linked = playlistTrackDao.getLinkedAudioMediaIdList(playlistId).toSet()
                    var audioMediaIdList = resolvedIdList.filter { it !in linked }
                    // 이미 있던 곡은 받는 쪽 번호를 따른다. 보내는 쪽에만 번호가 있으면 담지 않는다.
                    if (playlistTypeOf(playlistId) == PlaylistType.KARAOKE) {
                        val numbered = audioMediaDao.filterKaraokeNumbered(audioMediaIdList).toSet()
                        audioMediaIdList = audioMediaIdList.filter { it in numbered }
                    }
                    if (audioMediaIdList.isEmpty()) return@forEach
                    addTrackWithSyncPlaylist(
                        playlistId = playlistId,
                        audioMediaIdList = audioMediaIdList,
                        shouldInsertAtTop = false,
                        createdTimeByAudioMediaId = if (plan.keepsOriginalTime) {
                            addition.createdTimeMillisByAudioMedia.mapKeys { it.key.resolve(audioIdBySourceId) }
                        } else {
                            emptyMap()
                        },
                    )
                }
                val uncategorizedId = requireSystemPlaylistId(PlaylistType.UNCATEGORIZED)
                // 뺄 때도 같다 — 그 사이 빠진 곡을 넘기면 집계가 두 번 빠진다.
                val uncategorizedLinked = playlistTrackDao.getLinkedAudioMediaIdList(uncategorizedId).toSet()
                val uncategorizedRemovals = plan.uncategorizedRemovals.filter { it in uncategorizedLinked }
                if (uncategorizedRemovals.isNotEmpty()) {
                    deleteTrackWithSyncPlaylist(
                        playlistId = uncategorizedId,
                        audioMediaIdList = uncategorizedRemovals,
                    )
                }
                // 이전·복원은 addTrack 을 거치지 않으므로 비밀 곡의 격리를 여기서 지킨다. 드러난
                // 플레이리스트에는 비밀 필터가 없어, 거기 남으면 비밀모드가 꺼져 있어도 보인다.
                // 아직 "비밀 전체" 로 옮기기 전이라 담긴 플레이리스트로 가린다.
                val secretAudioMediaIds = addedAudioMediaIds.filter { isInAnySecretPlaylist(it) }
                if (secretAudioMediaIds.isNotEmpty()) {
                    moveBetweenTotals(secretAudioMediaIds, toSecret = true)
                    unlinkFromOpenPlaylists(secretAudioMediaIds)
                }
                // 노래방 연동이 없던 버전에서 온 곡은 번호만 가지고 온다.
                syncKaraokePlaylist(audioIdBySourceId.values.toList())
                // 프로젝트 곡이 없던 버전에서 온 곡은 출처만 가지고 온다. 이미 있던 곡도 받을 곳을 '미분류' 로 고르면 거기 담겨 온다.
                syncMelodyPlaylist(audioIdBySourceId.values + addedAudioMediaIds)

                plan.editProjects.forEach { project ->
                    audioEditProjectDao.upsert(
                        AudioEditProjectEntity(
                            audioMediaId = audioIdBySourceId.getValue(project.audioMediaId),
                            timelineJson = project.timelineJson,
                        )
                    )
                }
                plan.karaokePitches.forEach { pitch ->
                    karaokePitchDao.upsert(
                        KaraokePitchEntity(
                            audioMediaId = audioIdBySourceId.getValue(pitch.audioMediaId),
                            notesJson = pitch.notesJson,
                        )
                    )
                }
                plan.audioMediaThumbnailEdits.forEach { edit ->
                    thumbnailEditProjectDao.upsert(
                        AudioMediaThumbnailEditEntity(
                            audioMediaId = audioIdBySourceId.getValue(edit.targetId),
                            documentJson = edit.documentJson,
                        )
                    )
                }
                plan.playlistThumbnailEdits.forEach { edit ->
                    thumbnailEditProjectDao.upsert(
                        PlaylistThumbnailEditEntity(
                            playlistId = playlistIdBySourceId.getValue(edit.targetId),
                            documentJson = edit.documentJson,
                        )
                    )
                }
                stepDao.insertAllIgnoringExisting(
                    plan.steps.map { StepEntity(rawCreatedTime = it.createdTimeMillis, stepSensor = it.stepSensor) }
                )
                earTrainingRecordDao.insertNewAnsweredQuestions(
                    plan.answeredQuestions.map { question ->
                        AnsweredQuestionEntity(
                            answeredAt = question.answeredAtMillis,
                            sessionStartedAt = question.sessionStartedAtMillis,
                            mode = question.mode,
                            lesson = question.lesson,
                            choices = question.choices,
                            answer = question.answer,
                            chosen = question.chosen,
                            elapsedMs = question.elapsedMillis,
                            soundKind = question.soundKind,
                        )
                    }
                )
                earTrainingRecordDao.insertNewPassedTrainings(
                    plan.passedTrainings.map { PassedTrainingEntity(it.passedAtMillis, it.mode, it.lesson, it.choices) }
                )
                earTrainingRecordDao.insertNewEarnedBadges(
                    plan.earnedBadges.map { EarnedBadgeEntity(it.achievement, it.level, it.earnedAtMillis) }
                )
                customPracticeDao.insertNew(
                    plan.customPractices.map { practice ->
                        CustomPracticeEntity(
                            createdAt = practice.createdAtMillis,
                            name = practice.name,
                            soundKind = practice.soundKind,
                            choices = practice.choices,
                            level = practice.level,
                            listenLimit = practice.listenLimit,
                            questionCount = practice.questionCount,
                        )
                    }
                )
                fun MelodyMaterial.resolve(audioMedias: Map<Int, MigrationRef>): MelodyMaterial {
                    val ref = (this as? MelodyMaterial.AppAudio)?.let { audioMedias[it.audioMediaId] } ?: return this
                    return MelodyMaterial.AppAudio(ref.resolve(audioIdBySourceId))
                }
                plan.melodyProjects.forEach { (project, audioMedia, materialAudioMedias) ->
                    val score = project.score.mapMaterials { it.resolve(materialAudioMedias) }
                    melodyProjectDao.insert(
                        MelodyProjectEntity(
                            name = project.name,
                            scoreJson = MelodyScoreJson.encode(score),
                            createdTime = project.createdTimeMillis,
                            changedTime = project.changedTimeMillis,
                            savedTime = project.savedTimeMillis,
                            audioMediaId = audioMedia?.resolve(audioIdBySourceId),
                        )
                    )
                }
                if (plan.melodyProjectFills.isNotEmpty()) {
                    // 계획을 세운 뒤에 고쳤을 수 있어 지금 행을 다시 읽어 끊긴 자리만 바꾼다.
                    val rowByCreatedTime = melodyProjectDao.getAll().associateBy { it.createdTime }
                    plan.melodyProjectFills.forEach { fill ->
                        val row = rowByCreatedTime[fill.createdTimeMillis] ?: return@forEach
                        val score = MelodyScoreJson.decode(row.scoreJson) ?: return@forEach
                        val filled = fill.applyTo(score) { it.resolve(fill.materialAudioMedias) }
                        melodyProjectDao.updateLinks(
                            id = row.id,
                            scoreJson = if (filled == score) row.scoreJson else MelodyScoreJson.encode(filled),
                            audioMediaId = row.audioMediaId ?: fill.audioMedia?.resolve(audioIdBySourceId),
                            savedTime = row.savedTime ?: fill.savedTimeMillis,
                        )
                    }
                }
                if (plan.listenEvents.isNotEmpty()) {
                    val events = plan.listenEvents.map { event ->
                        ListenEventEntity(
                            audioMediaId = event.audioMedia?.resolve(audioIdBySourceId),
                            playlistId = event.playlist?.resolve(playlistIdBySourceId),
                            startedAt = event.startedAtMillis,
                            listenedMs = event.listenedMillis,
                            startReason = event.startReason.name,
                            isSecret = event.isSecret,
                        )
                    }
                    // 시각이 같은 기록은 이미 있는 것이다. 같은 백업을 두 번 되돌려도 늘지 않는다.
                    val insertedIds = listenEventDao.insertAllIgnoringExisting(events)
                    // 지난번에 못 받은 곡이 이번에 들어왔으면, 그때 곡 없이 넣어 둔 기록에 잇는다.
                    events.forEachIndexed { index, event ->
                        val audioMediaId = event.audioMediaId
                        if (insertedIds[index] == -1L && audioMediaId != null) {
                            listenEventDao.fillMissingAudioMedia(event.startedAt, audioMediaId)
                        }
                    }
                    listenEventDao.resyncSecret()
                }
                playlistIdBySourceId
            }
        }
    }

    /** 멜로디 프로젝트의 레이어가 이 기기 원본을 가리키는지. */
    suspend fun existsMelodyDeviceAudio(uri: String): Boolean =
        melodyProjectDao.getAll().mapNotNull { it.toMigrationOrNull() }
            .any { project -> project.score.materials.any { it is MelodyMaterial.DeviceAudio && it.uri == uri } }

    suspend fun addNewAudioMedia(
        newAudioMedia: AudioMediaEntity,
        requestedPlaylistId: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): AddNewAudioMediaResult {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                insertNewAudioMedia(newAudioMedia, requestedPlaylistId, shouldInsertAtTopOnDownload)
            }
        }
    }

    /**
     * 멜로디 프로젝트에서 나온 새 곡을 담고 프로젝트에 잇는다.
     *
     * 프로젝트가 비밀 곡의 것이면 잇지 않는다. 새 곡은 드러난 자리에 담길 수 있어, 옮겨 이으면 비밀이던
     * 프로젝트가 음악 만들기 탭에 나온다.
     */
    suspend fun addMelodyAudioMedia(
        projectId: Int,
        savedTime: Long,
        newAudioMedia: AudioMediaEntity,
        requestedPlaylistId: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): AddNewAudioMediaResult {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val linkedAudioMediaId = melodyProjectDao.getById(projectId)?.audioMediaId
                val added = insertNewAudioMedia(newAudioMedia, requestedPlaylistId, shouldInsertAtTopOnDownload)
                if (linkedAudioMediaId == null || !isSecretAudioMedia(linkedAudioMediaId)) {
                    melodyProjectDao.updateSaved(id = projectId, audioMediaId = added.audioMediaId, savedTime = savedTime)
                }
                added
            }
        }
    }

    /**
     * 곡의 소리를 멜로디 프로젝트에서 새로 만든 파일로 바꾼다. 옛 소리에서 나온 편집본과 노래방 음정은 지운다.
     *
     * @return 바꾸기 전의 곡. 더는 아무도 참조하지 않는 파일을 커밋한 뒤에 지우는 데 쓴다.
     */
    suspend fun replaceMelodyAudio(
        projectId: Int,
        savedTime: Long,
        audioMediaId: Int,
        audioFileNameWithExt: String,
        audioDurationSeconds: Long,
    ): AudioMediaEntity {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val previous = audioMediaDao.getDataById(audioMediaId)
                updateDurationWithSyncPlaylist(audioMediaId = audioMediaId, newDurationSeconds = audioDurationSeconds) {
                    audioMediaDao.replaceAudio(
                        id = audioMediaId,
                        audioFileNameWithExt = audioFileNameWithExt,
                        audioDurationSeconds = audioDurationSeconds,
                    )
                }
                audioEditProjectDao.deleteByAudioMediaId(audioMediaId)
                karaokePitchDao.deleteByAudioMediaId(audioMediaId)
                melodyProjectDao.updateSaved(id = projectId, audioMediaId = audioMediaId, savedTime = savedTime)
                previous
            }
        }
    }

    private suspend fun insertNewAudioMedia(
        newAudioMedia: AudioMediaEntity,
        requestedPlaylistId: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): AddNewAudioMediaResult {
        // 요청 대상이 실제 존재하면 그대로, 아니면 미분류로. 시스템 플레이리스트는 이 트랜잭션에서 보장 생성된다.
        val downloadTargetId = resolveDownloadTargetId(requestedPlaylistId)
        val isSecret = playlistTypeOf(downloadTargetId) == PlaylistType.SECRET
        // 프로젝트 곡은 받을 곳을 따르지 않는다. 비밀로 받을 때만 따른다 — 그러지 않으면 비밀로 저장한 곡이 드러난다.
        val resolvedPlaylistId = if (!isSecret && MelodyAudioSource.isMelodyOrEdited(newAudioMedia.source)) {
            requireSystemPlaylistId(PlaylistType.MELODY)
        } else {
            downloadTargetId
        }
        // 비밀 플레이리스트로 받는 곡은 드러난 "전체" 가 아니라 "비밀 전체" 에 담긴다.
        val totalType = if (isSecret) PlaylistType.SECRET_TOTAL else PlaylistType.TOTAL
        val totalId = requireSystemPlaylistId(totalType)
        val insertedAudioMediaId = audioMediaDao.insertAudioMedia(newAudioMedia).toInt()
        val totalPlaylist = addTrackWithSyncPlaylist(
            playlistId = totalId,
            audioMediaIdList = listOf(insertedAudioMediaId),
            shouldInsertAtTop = shouldInsertAtTopOnDownload,
        )

        if (resolvedPlaylistId != totalId) {
            addTrackWithSyncPlaylist(
                playlistId = resolvedPlaylistId,
                audioMediaIdList = listOf(insertedAudioMediaId),
                shouldInsertAtTop = shouldInsertAtTopOnDownload,
            )
        }
        // 복제본은 원본의 노래방 번호를 물려받는다.
        syncKaraokePlaylist(listOf(insertedAudioMediaId))
        return AddNewAudioMediaResult(
            audioMediaId = insertedAudioMediaId,
            totalPlaylist = totalPlaylist,
            totalPlaylistId = totalId,
            resolvedPlaylistId = resolvedPlaylistId,
        )
    }

    // 비밀모드는 보지 않는다 — 받을 곳은 요청할 때 정해졌고, 받는 사이 꺼졌다고 비밀로 받던 곡을 드러난 곳에 두면 안 된다.
    private suspend fun resolveDownloadTargetId(requestedPlaylistId: Int?): Int {
        val type = requestedPlaylistId?.let { playlistDao.getTypeById(it) }
            ?.let { runCatching { PlaylistType.valueOf(it) }.getOrNull() }
        return if (type?.canBeDownloadTarget == true) requestedPlaylistId else requireSystemPlaylistId(PlaylistType.UNCATEGORIZED)
    }

    suspend fun updateAudioMedia(
        id: Int,
        name: String?,
        artist: String?,
        description: String?,
        lyricFileNameWithExt: String?,
    ) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                audioMediaDao.updateAudioMedia(
                    id = id,
                    name = name,
                    artist = artist,
                    description = description,
                    lyricFileNameWithExt = lyricFileNameWithExt,
                )
            }
        }
    }

    /**
     * 사용자가 고른 썸네일을 입힌다. 정본은 그대로 남아 [clearCustomImage] 로 되돌릴 수 있다.
     *
     * 꾸민 문서는 지운다 — 새 그림 위에 옛 합성이 다시 열리면 안 된다. 편집 화면은 이 뒤에 새 문서를 쓴다.
     */
    suspend fun applyCustomImage(audioMediaId: Int, customImageFileNameWithExt: String): List<String> =
        updateImageWithSyncPlaylist(audioMediaId) { before ->
            audioMediaDao.applyCustomImage(audioMediaId, customImageFileNameWithExt)
            deleteThumbnailEditDocument(audioMediaId)
            listOfNotNull(before.customImageFileNameWithExt)
        }

    suspend fun clearCustomImage(audioMediaId: Int): List<String> =
        updateImageWithSyncPlaylist(audioMediaId) { before ->
            audioMediaDao.clearCustomImage(audioMediaId)
            // 기본 썸네일로 돌아간 자리에 옛 합성이 다시 열리면 안 된다.
            deleteThumbnailEditDocument(audioMediaId)
            listOfNotNull(before.customImageFileNameWithExt)
        }

    /**
     * 옮겨 온 곡은 꾸민 결과가 정본 자리에 들어 있다. 문서의 바탕이던 원본을 정본으로, 꾸민 결과를 고른
     * 썸네일로 나눠 [clearCustomImage] 가 원본으로 가게 한다. 보이는 썸네일은 바뀌지 않는다.
     */
    suspend fun separateOriginalImage(audioMediaId: Int, originalImageFileNameWithExt: String) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val before = audioMediaDao.getDataById(audioMediaId)
                val editedImage = before.imageFileNameWithExt
                if (before.customImageFileNameWithExt != null || editedImage == null) return@immediateTransaction
                if (editedImage == originalImageFileNameWithExt) return@immediateTransaction
                audioMediaDao.replaceImage(audioMediaId, originalImageFileNameWithExt)
                audioMediaDao.applyCustomImage(audioMediaId, editedImage)
            }
        }
    }

    /** 썸네일은 그대로 두고 편집 문서만 남긴다. */
    suspend fun saveThumbnailEditDocument(audioMediaId: Int, documentJson: String) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                audioMediaDao.updateThumbnailEditedTime(audioMediaId, Clock.System.now().toEpochMilliseconds())
                thumbnailEditProjectDao.upsert(
                    AudioMediaThumbnailEditEntity(audioMediaId = audioMediaId, documentJson = documentJson)
                )
            }
        }
    }

    private suspend fun deleteThumbnailEditDocument(audioMediaId: Int) {
        thumbnailEditProjectDao.deleteByAudioMediaId(audioMediaId)
        audioMediaDao.updateThumbnailEditedTime(audioMediaId, null)
    }

    /** 정본을 다시 정한다. 옛 정본과 가리고 있던 선택이 함께 떨어져 나간다. */
    suspend fun replaceImage(audioMediaId: Int, imageFileNameWithExt: String): List<String> =
        updateImageWithSyncPlaylist(audioMediaId) { before ->
            audioMediaDao.replaceImage(audioMediaId, imageFileNameWithExt)
            // 문서의 바탕이 가리키던 정본이 이 호출로 지워진다.
            deleteThumbnailEditDocument(audioMediaId)
            listOfNotNull(before.imageFileNameWithExt, before.customImageFileNameWithExt)
        }

    /**
     * 플레이리스트 커버는 첫 곡의 썸네일에서 온다. 곡의 썸네일이 바뀌면 같은 트랜잭션에서 따라가야
     * 커버만 옛 그림으로 남지 않는다.
     *
     * 돌려주는 값은 이 변경으로 아무도 참조하지 않게 된 이미지 파일명들이다.
     */
    private suspend fun updateImageWithSyncPlaylist(
        audioMediaId: Int,
        block: suspend (before: AudioMediaEntity) -> List<String>,
    ): List<String> {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val orphanFileNames = block(audioMediaDao.getDataById(audioMediaId))
                playlistTrackDao.getLinkedPlaylistIdList(audioMediaId).forEach { playlistId ->
                    syncPlaylistWhenUpdateTrack(playlistId)
                }
                orphanFileNames
            }
        }
    }

    /**
     * 편집본을 음원에 연결한다. 재생 길이가 바뀌므로 플레이리스트 재생시간 합계까지 한 트랜잭션에서 보정한다.
     * 다시 편집할 수 있도록 편집 상태([timelineJson])도 같은 트랜잭션에서 저장한다.
     * 편집본을 만드는 사이 원본이 [sourceAudioFileNameWithExt] 가 아닌 다른 앱 파일로 바뀌었으면 실패한다.
     */
    suspend fun applyEditedAudio(
        audioMediaId: Int,
        sourceAudioFileNameWithExt: String?,
        editedAudioFileNameWithExt: String,
        editedAudioDurationSeconds: Long,
        timelineJson: String,
    ) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // 기기로 옮기면 앱 파일 이름이 없어지지만 소리는 같다
                val currentFileNameWithExt = audioMediaDao.getDataById(audioMediaId).audioFileNameWithExt
                check(
                    sourceAudioFileNameWithExt == null ||
                        currentFileNameWithExt == null ||
                        sourceAudioFileNameWithExt == currentFileNameWithExt
                ) { "편집하는 사이 원본이 바뀌었습니다." }
                updateDurationWithSyncPlaylist(
                    audioMediaId = audioMediaId,
                    newDurationSeconds = editedAudioDurationSeconds,
                ) {
                    audioMediaDao.applyEditedAudio(
                        id = audioMediaId,
                        editedAudioFileNameWithExt = editedAudioFileNameWithExt,
                        editedAudioDurationSeconds = editedAudioDurationSeconds,
                        audioEditedTime = Clock.System.now().toEpochMilliseconds(),
                    )
                }
                audioEditProjectDao.upsert(
                    AudioEditProjectEntity(audioMediaId = audioMediaId, timelineJson = timelineJson)
                )
            }
        }
    }

    /** 재생되는 음원은 그대로 두고 편집 상태만 남긴다. */
    suspend fun saveAudioEditTimeline(audioMediaId: Int, timelineJson: String) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                audioMediaDao.updateAudioEditedTime(audioMediaId, Clock.System.now().toEpochMilliseconds())
                audioEditProjectDao.upsert(
                    AudioEditProjectEntity(audioMediaId = audioMediaId, timelineJson = timelineJson)
                )
            }
        }
    }

    /** 편집본 연결을 해제해 원본으로 되돌린다. 길이도 원본 길이로 되돌아가고, 편집 상태도 지운다. */
    suspend fun clearEditedAudio(audioMediaId: Int) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val originDurationSeconds = audioMediaDao.getDataById(audioMediaId).rawAudioDurationSeconds ?: 0
                updateDurationWithSyncPlaylist(
                    audioMediaId = audioMediaId,
                    newDurationSeconds = originDurationSeconds,
                ) {
                    audioMediaDao.clearEditedAudio(id = audioMediaId)
                }
                audioEditProjectDao.deleteByAudioMediaId(audioMediaId)
            }
        }
    }

    /**
     * 음원의 실제 재생 길이가 바뀔 때 쓰는 공통 경로.
     *
     * 플레이리스트의 rawPlayTimeDuration은 트랙을 넣고 뺄 때마다 가감되는 누적값이고 재계산 경로가 없다.
     * 그래서 음원 길이가 바뀌면 그 차이만큼 직접 보정해줘야 한다.
     *
     * 기준값은 **반드시 [update] 전에** 읽는다. getTotalAudioDuration이 편집본 길이를 우선 집계하므로
     * update를 먼저 하면 바뀐 값이 조회되어 delta가 0이 된다.
     */
    private suspend fun updateDurationWithSyncPlaylist(
        audioMediaId: Int,
        newDurationSeconds: Long,
        update: suspend () -> Unit,
    ) {
        val oldDurationSeconds = audioMediaDao.getTotalAudioDuration(listOf(audioMediaId))
        update()

        val delta = newDurationSeconds - oldDurationSeconds
        if (delta == 0L) return

        playlistTrackDao.getLinkedPlaylistIdList(audioMediaId).forEach { playlistId ->
            val playlist = playlistDao.getPlaylistById(playlistId)
            playlistDao.updatePlaylist(
                id = playlistId,
                rawPlayTimeDuration = playlist.rawPlayTimeDuration + delta,
            )
        }
    }

    suspend fun deleteAudioMedia(audioMediaId: Int) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // 남기면 비밀이던 프로젝트가 음악 만들기 탭에 드러난다. 트랙을 끊고 나면 비밀 곡이었는지 알 수 없다.
                if (isSecretAudioMedia(audioMediaId)) melodyProjectDao.deleteByAudioMediaId(audioMediaId)
                val playlistIdList = playlistTrackDao.getLinkedPlaylistIdList(audioMediaId)
                playlistIdList.forEach { linkedPlaylistId ->
                    deleteTrackWithSyncPlaylist(linkedPlaylistId, listOf(audioMediaId))
                }
                audioMediaDao.deleteById(audioMediaId)
            }
        }
    }

    suspend fun deleteOrphanAudioMedia(): List<AudioMediaEntity> {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val orphanList = audioMediaDao.getOrphanAudioMediaList()
                orphanList.forEach { orphan ->
                    // 담긴 곳이 없어 비밀 곡이었는지 알 수 없다. 남겨서 드러내느니 함께 지운다.
                    melodyProjectDao.deleteByAudioMediaId(orphan.id)
                    audioMediaDao.deleteById(orphan.id)
                }
                orphanList
            }
        }
    }

    suspend fun addPlaylist(title: String, type: PlaylistType): Int {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // 목록 맨 뒤에 오도록 현재 최대 sequence + 1을 부여한다.
                // MAX 조회와 insert를 한 트랜잭션으로 묶어 동시 추가 시 sequence 중복을 막는다.
                val nextSequence = playlistDao.getMaxSequence() + 1
                playlistDao.insertPlaylist(
                    PlaylistEntity(
                        name = title,
                        description = "",
                        audioMediaCount = 0,
                        rawPlayTimeDuration = 0,
                        isCustomImage = false,
                        sequence = nextSequence,
                        type = type.name,
                    ).clampText()
                ).toInt()
            }
        }
    }

    suspend fun deletePlaylist(playlistId: Int) {
        // 즐겨찾기를 포함한 시스템 플레이리스트는 지울 수 없다.
        if (playlistTypeOf(playlistId)?.isSystem == true) {
            error("시스템 플레이리스트는 지울 수 없다.")
        }

        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val linkedAudioMediaIdList = playlistTrackDao.getLinkedAudioMediaIdList(playlistId)
                playlistTrackDao.deletePlaylistTrackByPlaylistId(playlistId)
                syncUncategorizedPlaylistWhenDeleteTrack(linkedAudioMediaIdList)
                playlistDao.deleteById(playlistId)
                restoreToTotalWhenNoLongerSecret(linkedAudioMediaIdList)
                unlinkSecretFavoriteWhenNoLongerSecret(linkedAudioMediaIdList)
            }
        }
    }

    /** 걷어낸 사용자 썸네일의 파일 이름을 돌려준다. 고른 사진이 없었으면 null 이다. */
    suspend fun resetPlaylistImage(playlistId: Int): String? {
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val playlist = playlistDao.getPlaylistById(playlistId)
                // 임시 저장한 문서는 고른 사진이 없어도 있을 수 있다.
                thumbnailEditProjectDao.deleteByPlaylistId(playlistId)
                if (!playlist.isCustomImage) return@immediateTransaction null

                val firstTrackImage = suspendRunCatching {
                    playlistTrackDao.getFirstAudioMediaWithNoLock(playlistId)
                }.getOrNull()?.audioMediaEntity?.displayImageFileNameWithExt

                playlistDao.updatePlaylistImage(playlistId, firstTrackImage, isCustomImage = false)
                playlist.imageFileNameWithExt
            }
        }
    }

    /** 돌려주는 값은 비밀 플레이리스트에 담느라 다른 플레이리스트에서 빠진 곡 수다. */
    suspend fun addTrack(playlistId: Int, audioMediaIdList: List<Int>, shouldInsertAtTop: Boolean = false): Int {
        if (isAutoManagedPlaylist(playlistId)) {
            error("시스템이 채우는 플레이리스트에는 추가할 수 없다.")
        }

        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                addTrackWithSyncPlaylist(playlistId, audioMediaIdList, shouldInsertAtTop)
                syncUncategorizedPlaylistWhenAddTrack(audioMediaIdList)
                if (playlistTypeOf(playlistId) == PlaylistType.SECRET) {
                    moveBetweenTotals(audioMediaIdList, toSecret = true)
                    unlinkFromOpenPlaylists(audioMediaIdList)
                } else {
                    0
                }
            }
        }
    }

    /**
     * 비밀 플레이리스트에서 모두 빼고 [playlistId] 에 담는다. 나눠 하면 담기가 실패할 때 비밀에서만 빠진 곡이 드러난다.
     * '미분류' 면 따로 담지 않는다 — 빠진 곡은 어느 내 플레이리스트에도 없어 저절로 '미분류' 로 간다.
     */
    suspend fun releaseFromSecretAndAddTrack(playlistId: Int, audioMediaIdList: List<Int>, shouldInsertAtTop: Boolean = false) {
        // 비밀 쪽으로 담으면 '전체' 로 되돌린 곡이 비밀 플레이리스트에 들어가 격리가 깨진다.
        val type = playlistTypeOf(playlistId)
        val isUncategorized = type == PlaylistType.UNCATEGORIZED
        require(type != null && (isUncategorized || !type.isAutoManaged) && !type.isSecret) { "드러난 플레이리스트에만 담는다: $type" }
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                audioMediaIdList
                    .flatMap { id -> playlistTrackDao.getLinkedPlaylistIdList(id).map { it to id } }
                    .filter { (linkedId, _) -> playlistTypeOf(linkedId) == PlaylistType.SECRET }
                    .groupBy({ it.first }, { it.second })
                    .forEach { (secretId, ids) -> deleteTrackWithSyncPlaylist(secretId, ids) }
                restoreToTotalWhenNoLongerSecret(audioMediaIdList)
                unlinkSecretFavoriteWhenNoLongerSecret(audioMediaIdList)
                if (isUncategorized) {
                    syncUncategorizedPlaylistWhenDeleteTrack(audioMediaIdList, shouldInsertAtTop)
                } else {
                    addTrackWithSyncPlaylist(playlistId, audioMediaIdList, shouldInsertAtTop)
                    syncUncategorizedPlaylistWhenAddTrack(audioMediaIdList)
                }
            }
        }
    }

    /**
     * 자동으로 채워지는 곳(전체·미분류)은 건드리지 않고, 비밀 계열은 그대로 두고, 그 사이의
     * 드러난 플레이리스트만 끊는다. 미분류는 비밀에 담긴 순간 이미 빠졌다.
     *
     * 돌려주는 값은 한 군데라도 빠진 곡의 수다.
     */
    private suspend fun unlinkFromOpenPlaylists(audioMediaIdList: List<Int>): Int {
        // 플레이리스트별로 묶어 한 번에 뺀다. 곡마다 빼면 그 플레이리스트의 집계 동기화가 곡 수만큼 돈다.
        val audioMediaIdsByPlaylist = mutableMapOf<Int, MutableList<Int>>()
        val typeByPlaylist = mutableMapOf<Int, PlaylistType?>()
        audioMediaIdList.forEach { audioMediaId ->
            playlistTrackDao.getLinkedPlaylistIdList(audioMediaId).forEach { playlistId ->
                val type = typeByPlaylist.getOrPut(playlistId) { playlistTypeOf(playlistId) } ?: return@forEach
                if (type.isAutoManaged || type.isSecret) return@forEach
                audioMediaIdsByPlaylist.getOrPut(playlistId) { mutableListOf() }.add(audioMediaId)
            }
        }
        audioMediaIdsByPlaylist.forEach { (playlistId, ids) -> deleteTrackWithSyncPlaylist(playlistId, ids) }
        return audioMediaIdsByPlaylist.values.flatten().distinct().size
    }

    suspend fun deleteTrack(playlistId: Int, audioMediaIdList: List<Int>) {
        if (isAutoManagedPlaylist(playlistId)) {
            error("시스템이 채우는 플레이리스트에서는 지울 수 없다.")
        }
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                deleteTrackWithSyncPlaylist(playlistId, audioMediaIdList)
                syncUncategorizedPlaylistWhenDeleteTrack(audioMediaIdList)
                restoreToTotalWhenNoLongerSecret(audioMediaIdList)
                unlinkSecretFavoriteWhenNoLongerSecret(audioMediaIdList)
            }
        }
    }

    /**
     * 비밀 곡은 "전체" 가 아니라 "비밀 전체" 에 담긴다. 이미 옮겨진 곡은 건드리지 않는다 —
     * 집계는 넘긴 개수만큼 가감하므로 두 번 넣으면 어긋난다.
     */
    private suspend fun moveBetweenTotals(audioMediaIdList: List<Int>, toSecret: Boolean) {
        val fromId = requireSystemPlaylistId(if (toSecret) PlaylistType.TOTAL else PlaylistType.SECRET_TOTAL)
        val toId = requireSystemPlaylistId(if (toSecret) PlaylistType.SECRET_TOTAL else PlaylistType.TOTAL)
        val linkedByAudioMedia = audioMediaIdList.associateWith { playlistTrackDao.getLinkedPlaylistIdList(it) }
        val toRemove = audioMediaIdList.filter { fromId in linkedByAudioMedia.getValue(it) }
        val toAdd = audioMediaIdList.filter { toId !in linkedByAudioMedia.getValue(it) }
        if (toRemove.isNotEmpty()) deleteTrackWithSyncPlaylist(fromId, toRemove)
        if (toAdd.isNotEmpty()) addTrackWithSyncPlaylist(toId, toAdd, shouldInsertAtTop = false)
        // 들은 기록도 곡을 따라 옮긴다. 읽는 자리마다 비밀 곡을 걸러내지 않기 위해서다.
        if (toSecret) listenEventDao.setSecret(audioMediaIdList) else listenEventDao.releaseFromSecret(audioMediaIdList)
        syncKaraokePlaylist(audioMediaIdList)
        syncMelodyPlaylist(audioMediaIdList)
    }

    /** 비밀 플레이리스트에서 빠져 더 이상 비밀이 아닌 곡은 "전체" 로 돌아온다. 돌아오지 않으면 어디에도 보이지 않는다. */
    private suspend fun restoreToTotalWhenNoLongerSecret(audioMediaIdList: List<Int>) {
        val restored = audioMediaIdList.filter { isSecretAudioMedia(it) && !isInAnySecretPlaylist(it) }
        if (restored.isNotEmpty()) moveBetweenTotals(restored, toSecret = false)
    }

    /** 비밀 플레이리스트에서 빠져 더 이상 비밀이 아닌 곡은 비밀 찜에도 남을 수 없다. */
    private suspend fun unlinkSecretFavoriteWhenNoLongerSecret(audioMediaIdList: List<Int>) {
        val secretFavoriteId = playlistDao.getPlaylistIdByType(PlaylistType.SECRET_FAVORITE.name) ?: return
        val linked = playlistTrackDao.getLinkedAudioMediaIdList(secretFavoriteId).toSet()
        // 실제로 담긴 것만 넘긴다 — 집계는 넘긴 개수만큼 빼므로 없는 곡을 섞으면 어긋난다.
        val toUnlink = audioMediaIdList.filter { it in linked && !isInAnySecretPlaylist(it) }
        if (toUnlink.isNotEmpty()) deleteTrackWithSyncPlaylist(secretFavoriteId, toUnlink)
    }

    /** 비밀 곡인가. 일반 곡이 "전체" 에 담긴 것과 같이, 비밀 곡은 "비밀 전체" 에 담긴 것이다. */
    private suspend fun isSecretAudioMedia(audioMediaId: Int): Boolean =
        playlistTrackDao.getLinkedPlaylistIdList(audioMediaId)
            .any { playlistTypeOf(it) == PlaylistType.SECRET_TOTAL }

    /**
     * 비밀로 남을 이유가 아직 있는가. **비밀 곡인지와 다른 질문이다** — 마지막 비밀 플레이리스트에서
     * 빠지는 순간을 잡아야 하고, 그 순간에도 곡은 아직 "비밀 전체" 에 담겨 있다.
     */
    private suspend fun isInAnySecretPlaylist(audioMediaId: Int): Boolean =
        playlistTrackDao.getLinkedPlaylistIdList(audioMediaId)
            .any { playlistTypeOf(it) == PlaylistType.SECRET }

    // 즐겨찾기 on/off. 미분류 동기화를 하지 않는 전용 경로(즐겨찾기는 분류와 직교).
    suspend fun setFavorite(audioMediaId: Int, isFavorite: Boolean) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // 비밀 곡의 찜은 일반 즐겨찾기와 섞이지 않게 다른 플레이리스트로 간다.
                val favoriteType =
                    if (isSecretAudioMedia(audioMediaId)) PlaylistType.SECRET_FAVORITE else PlaylistType.FAVORITE
                val favoriteId = requireSystemPlaylistId(favoriteType)
                val already = favoriteId in playlistTrackDao.getLinkedPlaylistIdList(audioMediaId)
                when {
                    isFavorite && !already ->
                        addTrackWithSyncPlaylist(favoriteId, listOf(audioMediaId), shouldInsertAtTop = false)

                    !isFavorite && already ->
                        deleteTrackWithSyncPlaylist(favoriteId, listOf(audioMediaId))
                }
            }
        }
    }

    /** 번호를 붙이거나 떼고, 노래방 연동을 그에 맞춘다. [tjKaraokeNumber] 가 null 이면 뗀다. */
    suspend fun setKaraokeNumber(audioMediaId: Int, tjKaraokeNumber: String?) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                if (tjKaraokeNumber == null) {
                    audioMediaDao.clearKaraokeNumber(audioMediaId)
                } else {
                    audioMediaDao.updateKaraokeNumber(audioMediaId, tjKaraokeNumber)
                }
                syncKaraokePlaylist(listOf(audioMediaId))
            }
        }
    }

    private suspend fun syncKaraokePlaylist(audioMediaIdList: List<Int>) {
        syncConditionalPlaylist(
            type = PlaylistType.KARAOKE,
            audioMediaIdList = audioMediaIdList,
            matchingIdList = audioMediaDao.filterKaraokeNumbered(audioMediaIdList),
        )
    }

    /** 프로젝트 곡은 여기 담긴 것으로 분류가 끝난다. 미분류에서는 뺀다. */
    private suspend fun syncMelodyPlaylist(audioMediaIdList: List<Int>) {
        val melodyIdList = syncConditionalPlaylist(
            type = PlaylistType.MELODY,
            audioMediaIdList = audioMediaIdList,
            matchingIdList = audioMediaIdList.filter { MelodyAudioSource.isMelodyOrEdited(audioMediaDao.getDataById(it).source) },
        )
        syncUncategorizedPlaylistWhenAddTrack(melodyIdList)
    }

    /** [audioMediaIdList] 중 [matchingIdList] 에 든 드러난 곡은 담고 나머지는 뺀다. 담겨 있게 된 곡을 돌려준다. */
    private suspend fun syncConditionalPlaylist(
        type: PlaylistType,
        audioMediaIdList: List<Int>,
        matchingIdList: List<Int>,
    ): List<Int> {
        if (audioMediaIdList.isEmpty()) return emptyList()
        val playlistId = requireSystemPlaylistId(type)
        val linked = playlistTrackDao.getLinkedAudioMediaIdList(playlistId).toSet()
        val matching = matchingIdList.toSet()
        val (shouldLink, shouldUnlink) = audioMediaIdList.distinct()
            .partition { it in matching && !isSecretAudioMedia(it) }
        // 실제로 바뀌는 것만 넘긴다 — 집계는 넘긴 개수만큼 가감하므로 이미 담긴 곡을 섞으면 어긋난다.
        val toAdd = shouldLink.filter { it !in linked }
        val toRemove = shouldUnlink.filter { it in linked }
        if (toAdd.isNotEmpty()) addTrackWithSyncPlaylist(playlistId, toAdd, shouldInsertAtTop = false)
        if (toRemove.isNotEmpty()) deleteTrackWithSyncPlaylist(playlistId, toRemove)
        return shouldLink
    }

    // 시스템 플레이리스트가 없으면 만든다. 앱 시작 시 멱등 호출.
    suspend fun ensureSystemPlaylists() {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // 하나라도 빠지면 이전·복원이 통째로 실패한다 — 받는 쪽 계획이 시스템
                // 플레이리스트는 이미 있다고 보고 id 를 찾기 때문이다.
                PlaylistType.entries.filter { it.isSystem }.forEach { ensureSystemPlaylist(it) }
            }
        }
    }

    private suspend fun ensureSystemPlaylist(type: PlaylistType) {
        if (playlistDao.getPlaylistIdByType(type.name) != null) return
        playlistDao.insertPlaylist(
            PlaylistEntity(
                name = type.defaultName,
                description = "",
                audioMediaCount = 0,
                rawPlayTimeDuration = 0,
                isCustomImage = false,
                sequence = 0,
                type = type.name,
            ).clampText()
        )
        // 번호는 이 플레이리스트보다 먼저 붙어 있을 수 있다. 처음 만들 때 이미 붙은 번호를 모아 담는다.
        if (type == PlaylistType.KARAOKE) syncKaraokePlaylist(audioMediaDao.getKaraokeNumberedIdList())
        // 이 플레이리스트가 생기기 전에 만든 곡도 담는다.
        if (type == PlaylistType.MELODY) {
            syncMelodyPlaylist(audioMediaDao.getAll().sortedWith(compareBy({ it.rawCreatedTime }, { it.id })).map { it.id })
        }
    }

    private suspend fun isAutoManagedPlaylist(playlistId: Int): Boolean = playlistTypeOf(playlistId)?.isAutoManaged == true

    private suspend fun playlistTypeOf(playlistId: Int): PlaylistType? =
        playlistDao.getTypeById(playlistId)?.let { runCatching { PlaylistType.valueOf(it) }.getOrNull() }

    private suspend fun requireSystemPlaylistId(type: PlaylistType): Int {
        playlistDao.getPlaylistIdByType(type.name)?.let { return it }
        // 없으면(신규 설치 첫 접근 등) 같은 트랜잭션 안에서 즉시 생성해 보장한다.
        ensureSystemPlaylist(type)
        return playlistDao.getPlaylistIdByType(type.name)
            ?: error("${type.name} 플레이리스트 생성에 실패했습니다.")
    }

    // 담겨 있어도 분류로 치지 않는 플레이리스트 id 집합. 미분류 orphan 판정에서 제외 대상.
    private suspend fun unclassifyingPlaylistIds(): Set<Int> {
        return PlaylistType.entries
            .filter { it.isSystem && it != PlaylistType.MELODY }
            .mapNotNull { playlistDao.getPlaylistIdByType(it.name) }
            .toSet()
    }

    suspend fun updateTrackSequence(playlistId: Int, audioMediaId: Int, oldSequence: Int, newSequence: Int) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                playlistTrackDao.updateSequence(playlistId, audioMediaId, oldSequence, newSequence)
                syncPlaylistWhenUpdateTrack(playlistId)
            }
        }
    }

    suspend fun reorderTracks(playlistId: Int, orderedAudioMediaIds: List<Int>) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                orderedAudioMediaIds.forEachIndexed { index, audioMediaId ->
                    playlistTrackDao.setSequence(playlistId, audioMediaId, sequence = index + 1)
                }
                syncPlaylistWhenUpdateTrack(playlistId)
            }
        }
    }

    suspend fun updatePlaylistSequences(orderedPlaylistIds: List<Int>) {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                orderedPlaylistIds.forEachIndexed { index, id ->
                    // base playlist(sequence 0)보다 뒤로 배치되도록 1부터 부여
                    playlistDao.updateSequence(id = id, sequence = index + 1)
                }
            }
        }
    }

    private suspend fun addTrackWithSyncPlaylist(
        playlistId: Int,
        audioMediaIdList: List<Int>,
        shouldInsertAtTop: Boolean,
        createdTimeByAudioMediaId: Map<Int, Long> = emptyMap(),
    ): PlaylistEntity {
        // 이미 담긴 곡은 넘기지 않는다 — 행은 REPLACE 로 하나만 남아도 집계는 넘긴 개수만큼 더해진다.
        val linked = playlistTrackDao.getLinkedAudioMediaIdList(playlistId).toSet()
        val audioMediaIdList = audioMediaIdList.distinct().filter { it !in linked }
        if (audioMediaIdList.isEmpty()) return playlistDao.getPlaylistById(playlistId)
        val targetList = if (shouldInsertAtTop) {
            playlistTrackDao.increaseSequenceAll(playlistId = playlistId, offset = audioMediaIdList.size)
            audioMediaIdList.withIndex().map { (index, audioMediaId) ->
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    audioMediaId = audioMediaId,
                    sequence = index + 1,
                )
            }
        } else {
            val nextSequence = playlistTrackDao.getMaxSequence(playlistId) + 1
            audioMediaIdList.withIndex().map { (index, audioMediaId) ->
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    audioMediaId = audioMediaId,
                    sequence = nextSequence + index,
                ).let { track -> createdTimeByAudioMediaId[audioMediaId]?.let { track.copy(rawCreatedTime = it) } ?: track }
            }
        }

        playlistTrackDao.insertPlaylistTrackList(targetList)
        return syncPlaylistWhenAddTrack(
            playlistId = playlistId,
            audioMediaIdList = audioMediaIdList,
        )
    }

    private suspend fun deleteTrackWithSyncPlaylist(playlistId: Int, audioMediaIdList: List<Int>): PlaylistEntity {
        playlistTrackDao.deletePlaylistTracks(playlistId, audioMediaIdList)
        return syncPlaylistWhenDeleteTrack(
            playlistId = playlistId,
            audioMediaIdList = audioMediaIdList,
        )
    }

    private suspend fun syncPlaylistWhenAddTrack(
        playlistId: Int,
        audioMediaIdList: List<Int>
    ): PlaylistEntity {
        val firstAudioTrack = playlistTrackDao.getFirstAudioMediaWithNoLock(playlistId)
        val playlist = firstAudioTrack.playlistEntity

        val addTrackCount = audioMediaIdList.count()
        val addDuration = audioMediaDao.getTotalAudioDuration(audioMediaIdList)

        val newAudioMediaCount = playlist.audioMediaCount + addTrackCount
        val newPlayTimeDuration = playlist.rawPlayTimeDuration + addDuration
        val newImageFileNameWithExt = playlist.isCustomImage.takeUnless { it }?.let {
            firstAudioTrack.audioMediaEntity.displayImageFileNameWithExt
        }

        playlistDao.updatePlaylist(
            id = playlistId,
            audioMediaCount = newAudioMediaCount,
            rawPlayTimeDuration = newPlayTimeDuration,
            imageFileNameWithExt = newImageFileNameWithExt,
        )

        return playlist.copy(
            audioMediaCount = newAudioMediaCount,
            rawPlayTimeDuration = newPlayTimeDuration,
            imageFileNameWithExt = newImageFileNameWithExt ?: playlist.imageFileNameWithExt,
        )
    }

    private suspend fun syncPlaylistWhenDeleteTrack(
        playlistId: Int,
        audioMediaIdList: List<Int>,
    ): PlaylistEntity {
        val firstAudioTrack = suspendRunCatching {
            playlistTrackDao.getFirstAudioMediaWithNoLock(playlistId)
        }.getOrNull()

        val playlist = firstAudioTrack?.playlistEntity ?: playlistDao.getPlaylistById(playlistId)

        val deleteTrackCount = audioMediaIdList.count()
        val deleteDuration = audioMediaDao.getTotalAudioDuration(audioMediaIdList)

        val newAudioMediaCount = playlist.audioMediaCount - deleteTrackCount
        val newPlayTimeDuration = playlist.rawPlayTimeDuration - deleteDuration
        val newImageFileNameWithExt = playlist.isCustomImage.takeUnless { it }?.let {
            firstAudioTrack?.audioMediaEntity?.displayImageFileNameWithExt
        }

        playlistDao.updatePlaylist(
            id = playlistId,
            audioMediaCount = newAudioMediaCount,
            rawPlayTimeDuration = newPlayTimeDuration,
            imageFileNameWithExt = newImageFileNameWithExt,
        )

        val shouldDeleteImage = firstAudioTrack == null && !playlist.isCustomImage
        if (shouldDeleteImage) playlistDao.deletePlaylistImage(playlistId)

        return playlist.copy(
            audioMediaCount = newAudioMediaCount,
            rawPlayTimeDuration = newPlayTimeDuration,
            imageFileNameWithExt =
                if (shouldDeleteImage) null
                else newImageFileNameWithExt ?: playlist.imageFileNameWithExt,
        )
    }

    private suspend fun syncPlaylistWhenUpdateTrack(playlistId: Int) {
        val firstTrack = playlistTrackDao.getFirstAudioMediaWithNoLock(playlistId)

        val playListEntity = firstTrack.playlistEntity
        if (playListEntity.isCustomImage) return

        // 썸네일 없이 들어온 곡에서 고른 것을 떼면 커버도 비어야 한다. updatePlaylist 는 COALESCE 라
        // null 을 넘겨도 옛 파일명이 남고, 그 파일은 곧 지워져 커버가 없는 파일을 가리키게 된다.
        val newImageFileNameWithExt = firstTrack.audioMediaEntity.displayImageFileNameWithExt
        if (newImageFileNameWithExt == null) {
            playlistDao.deletePlaylistImage(playListEntity.id)
        } else {
            playlistDao.updatePlaylist(playListEntity.id, imageFileNameWithExt = newImageFileNameWithExt)
        }
    }

    private suspend fun syncUncategorizedPlaylistWhenAddTrack(audioMediaIdList: List<Int>) {
        val uncategorizedId = requireSystemPlaylistId(PlaylistType.UNCATEGORIZED)
        val targetAudioMediaIdList = mutableListOf<Int>()

        audioMediaIdList.forEach { audioMediaId ->
            val linkedPlaylistIdList = playlistTrackDao.getLinkedPlaylistIdList(audioMediaId)
            if (uncategorizedId in linkedPlaylistIdList) {
                targetAudioMediaIdList += audioMediaId
            }
        }

        if (targetAudioMediaIdList.isEmpty()) return
        deleteTrackWithSyncPlaylist(uncategorizedId, targetAudioMediaIdList)
    }

    private suspend fun syncUncategorizedPlaylistWhenDeleteTrack(audioMediaIdList: List<Int>, shouldInsertAtTop: Boolean = false) {
        // 즐겨찾기·노래방 연동은 "분류"로 치지 않는다(미분류와 직교).
        // 분류로 치는 플레이리스트가 하나도 남지 않았으면 미분류로 되돌린다.
        val unclassifyingIds = unclassifyingPlaylistIds()
        val targetAudioMediaIdList = mutableListOf<Int>()

        audioMediaIdList.forEach { audioMediaId ->
            val linked = playlistTrackDao.getLinkedPlaylistIdList(audioMediaId)
            if (linked.none { it !in unclassifyingIds }) {
                targetAudioMediaIdList += audioMediaId
            }
        }

        if (targetAudioMediaIdList.isEmpty()) return

        val uncategorizedId = requireSystemPlaylistId(PlaylistType.UNCATEGORIZED)
        addTrackWithSyncPlaylist(
            playlistId = uncategorizedId,
            audioMediaIdList = targetAudioMediaIdList,
            shouldInsertAtTop = shouldInsertAtTop,
        )
    }

    /** 이 기기의 곡이 가리키는 원본이면 true. */
    suspend fun existsDeviceAudio(uri: String): Boolean = audioMediaDao.existsByDeviceAudioUri(uri)
}

data class AddNewAudioMediaResult(
    val audioMediaId: Int,
    val totalPlaylist: PlaylistEntity,
    val totalPlaylistId: Int,
    val resolvedPlaylistId: Int,
)
