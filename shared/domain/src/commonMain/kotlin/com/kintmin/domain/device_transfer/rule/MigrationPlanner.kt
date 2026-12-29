package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationListenEventAddition
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPreview
import com.kintmin.domain.device_transfer.model.MigrationPreviewMelodyProjects
import com.kintmin.domain.device_transfer.model.MigrationPreviewPlaylist
import com.kintmin.domain.device_transfer.model.MigrationRef
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.device_transfer.model.MigrationTrackAddition
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** 보내는 기기의 데이터를 받는 기기에 합치는 계획을 세운다. [target] 에는 시스템 플레이리스트가 모두 있어야 한다. */
object MigrationPlanner {

    private val creationOrder = compareBy<MigrationAudioMedia>({ it.createdTimeMillis }, { it.id })
    private val playlistOrder = compareBy<MigrationPlaylist>({ it.sequence }, { it.id })

    // 사용자가 만든 플레이리스트는 종류와 이름이 같을 때만 합칠 수 있다. 비밀과 일반이 섞이면 안 된다.
    private fun MigrationPlaylist.mergeKey() = type to name.trim()

    /** 받는 기기가 무엇을 받게 되는지. 파일을 받기 전에 물어볼 것을 모아 준다. */
    fun preview(source: MigrationSnapshot, target: MigrationSnapshot): MigrationPreview {
        val targetAudioKeys = target.audioMedias.map { SourceKey.of(it.source) }.toSet()
        val targetUserKeys = target.playlists.filterNot { it.type.isSystem }.map { it.mergeKey() }.toSet()
        val trackCountBySourcePlaylist = source.tracks.groupingBy { it.playlistId }.eachCount()
        val targetProjectTimes = target.melodyProjects.map { it.createdTimeMillis }.toSet()
        val visibleTargetProjectTimes = MigrationMelodyProjects.visible(target).map { it.createdTimeMillis }.toSet()
        fun summaryOf(projects: List<MigrationMelodyProject>) = MigrationPreviewMelodyProjects(
            newCount = projects.count { it.createdTimeMillis !in targetProjectTimes },
            existingCount = projects.count { it.createdTimeMillis in visibleTargetProjectTimes },
        )
        val newAudioMediaCount = source.audioMedias.map { SourceKey.of(it.source) }.toSet().count { it !in targetAudioKeys }
        return MigrationPreview(
            newAudioMediaCount = newAudioMediaCount,
            playlists = source.playlists.filterNot { it.type.isSystem }
                .sortedWith(playlistOrder)
                .distinctBy { it.mergeKey() }
                .map { playlist ->
                    MigrationPreviewPlaylist(
                        sourceId = playlist.id,
                        name = playlist.name,
                        audioMediaCount = trackCountBySourcePlaylist[playlist.id] ?: 0,
                        isSecret = playlist.type.isSecret,
                        isConflicting = playlist.mergeKey() in targetUserKeys,
                    )
                },
            // 플레이리스트가 하나도 없는 전송은 곡이나 프로젝트 단위 공유다.
            needsAudioMediaDestination = source.playlists.isEmpty() &&
                if (source.isMelodyProjectShare) newAudioMediaCount > 0 else source.audioMedias.isNotEmpty(),
            melodyProjectsWithSecret = summaryOf(source.melodyProjects),
            melodyProjectsWithoutSecret = summaryOf(MigrationMelodyProjects.visible(source)),
            allowsSecretDestination = source.melodyProjects.isEmpty(),
        )
    }

    fun plan(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        choice: MigrationChoice = MigrationChoice(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        today: LocalDate = Clock.System.now().toLocalDateTime(timeZone).date,
        keepsOriginalTime: Boolean = true,
    ): MigrationPlan {
        val targetAudioIdByKey = target.audioMedias.sortedWith(creationOrder)
            .distinctBy { SourceKey.of(it.source) }
            .associate { SourceKey.of(it.source) to it.id }
        val canonicalSourceAudios = source.audioMedias.sortedWith(creationOrder)
            .distinctBy { SourceKey.of(it.source) }
        val canonicalSourceIdByKey = canonicalSourceAudios.associate { SourceKey.of(it.source) to it.id }
        val newAudioMedias = canonicalSourceAudios.filter { SourceKey.of(it.source) !in targetAudioIdByKey }
        val audioRefBySourceId = source.audioMedias.associate { audio ->
            val key = SourceKey.of(audio.source)
            audio.id to (targetAudioIdByKey[key]?.let { MigrationRef.Existing(it) }
                ?: MigrationRef.Incoming(canonicalSourceIdByKey.getValue(key)))
        }

        val targetSystemIdByType = target.playlists.filter { it.type.isSystem }
            .sortedBy { it.id }
            .distinctBy { it.type }
            .associate { it.type to it.id }
        fun systemId(type: PlaylistType) =
            targetSystemIdByType[type] ?: error("받는 기기에 ${type.name} 플레이리스트가 없습니다.")

        val targetUserPlaylists = target.playlists.filterNot { it.type.isSystem }
        val targetUserIdByKey = targetUserPlaylists.sortedWith(playlistOrder)
            .distinctBy { it.mergeKey() }
            .associate { it.mergeKey() to it.id }
        // 받는 사람이 고르지 않은 것은 이름이 겹쳐도 새로 만든다 — 남의 플레이리스트가 내 것에 섞이면 안 된다.
        // 미리보기는 같은 키의 플레이리스트를 하나로 보여 주므로, 고른 것은 키 단위로 따른다.
        val mergingKeys = choice.mergingPlaylistSourceIds?.let { ids ->
            source.playlists.filter { it.id in ids }.map { it.mergeKey() }.toSet()
        }
        fun MigrationPlaylist.mergeTargetId(): Int? =
            if (mergingKeys == null || mergeKey() in mergingKeys) targetUserIdByKey[mergeKey()] else null
        val sourceUserPlaylists = source.playlists.filterNot { it.type.isSystem }.sortedWith(playlistOrder)
        val newPlaylists = sourceUserPlaylists
            .filter { it.mergeTargetId() == null }
            .distinctBy { it.mergeKey() }
        val newPlaylistIdByKey = newPlaylists.associate { it.mergeKey() to it.id }
        val playlistRefBySourceId = source.playlists.associate { playlist ->
            playlist.id to if (playlist.type.isSystem) {
                MigrationRef.Existing(systemId(playlist.type))
            } else {
                playlist.mergeTargetId()?.let { MigrationRef.Existing(it) }
                    ?: MigrationRef.Incoming(newPlaylistIdByKey.getValue(playlist.mergeKey()))
            }
        }

        val existingPairs = target.tracks
            .map { MigrationRef.Existing(it.playlistId) to MigrationRef.Existing(it.audioMediaId) }
            .toSet()
        val sourcePlaylistOrder = source.playlists.sortedWith(playlistOrder).withIndex()
            .associate { (index, playlist) -> playlist.id to index }
        val additions = LinkedHashMap<MigrationRef, LinkedHashSet<MigrationRef>>()
        val trackCreatedTimes = HashMap<MigrationRef, HashMap<MigrationRef, Long>>()
        source.tracks
            .filter { track -> source.playlists.none { it.id == track.playlistId && it.type == PlaylistType.UNCATEGORIZED } }
            .sortedWith(compareBy({ sourcePlaylistOrder[it.playlistId] ?: Int.MAX_VALUE }, { it.sequence }))
            .forEach { track ->
                val playlist = playlistRefBySourceId[track.playlistId] ?: return@forEach
                val audio = audioRefBySourceId[track.audioMediaId] ?: return@forEach
                if (playlist to audio !in existingPairs) {
                    additions.getOrPut(playlist) { LinkedHashSet() } += audio
                    // 같은 자리로 합쳐지는 행이 여럿이면 먼저 온 것(대표)의 시각을 쓴다.
                    track.createdTimeMillis?.let { trackCreatedTimes.getOrPut(playlist) { HashMap() }.getOrPut(audio) { it } }
                }
            }

        // 곡만 온 전송은 담을 자리가 없다. 받는 사람이 고른 플레이리스트로 보낸다.
        choice.audioMediaDestinationPlaylistId?.let { destinationId ->
            val destination = MigrationRef.Existing(destinationId)
            source.audioMedias.mapNotNull { audioRefBySourceId[it.id] }
                // 프로젝트를 받으려던 것이지 이미 있는 곡을 옮기려던 것이 아니다.
                .filter { it is MigrationRef.Incoming || !source.isMelodyProjectShare }
                .filter { destination to it !in existingPairs }
                .forEach { additions.getOrPut(destination) { LinkedHashSet() } += it }
        }

        // 보내는 쪽 전체 목록이 어긋나 있어도 새 곡은 반드시 전체에 들어가야 한다.
        additions.getOrPut(MigrationRef.Existing(systemId(PlaylistType.TOTAL))) { LinkedHashSet() } +=
            newAudioMedias.map { MigrationRef.Incoming(it.id) }

        val targetUserIds = targetUserPlaylists.map { it.id }.toSet()
        fun isUser(ref: MigrationRef) = ref is MigrationRef.Incoming ||
            (ref is MigrationRef.Existing && ref.id in targetUserIds)
        val categorized: Set<MigrationRef> =
            target.tracks.filter { it.playlistId in targetUserIds }.map { MigrationRef.Existing(it.audioMediaId) }.toSet() +
                additions.filterKeys(::isUser).values.flatten()

        val uncategorizedId = systemId(PlaylistType.UNCATEGORIZED)
        val newUncategorized = newAudioMedias.map { MigrationRef.Incoming(it.id) }.filter { it !in categorized }
        if (newUncategorized.isNotEmpty()) {
            additions.getOrPut(MigrationRef.Existing(uncategorizedId)) { LinkedHashSet() } += newUncategorized
        }
        val uncategorizedRemovals = target.tracks
            .filter { it.playlistId == uncategorizedId && MigrationRef.Existing(it.audioMediaId) in categorized }
            .map { it.audioMediaId }
        val melodyProjects = MigrationMelodyProjects.additions(source, target, audioRefBySourceId)
        val melodyProjectFills = MigrationMelodyProjects.fills(source, target, audioRefBySourceId)

        return MigrationPlan(
            newAudioMedias = newAudioMedias,
            newPlaylists = newPlaylists,
            trackAdditions = additions.filterValues { it.isNotEmpty() }
                .map { (playlist, audios) ->
                    MigrationTrackAddition(playlist, audios.toList(), trackCreatedTimes[playlist].orEmpty())
                },
            uncategorizedRemovals = uncategorizedRemovals,
            // 편집본 파일이 오지 않아도 배치는 옮긴다. 편집 화면이 그 배치로 열려 다시 저장할 수 있다.
            // 중복으로 합쳐져 빠진 곡의 배치도 남는 곡 하나로 모은다.
            editProjects = source.editProjects
                .mapNotNull { project ->
                    val incoming = audioRefBySourceId[project.audioMediaId] as? MigrationRef.Incoming
                    incoming?.let { project.copy(audioMediaId = it.sourceId) }
                }
                .distinctBy { it.audioMediaId },
            // 꾸민 문서는 **새로 들어오는 자리에만** 싣는다. 합쳐지는 곡과 플레이리스트의 것을
            // 덮으면 받는 쪽이 꾸며 둔 썸네일이 사라진다.
            audioMediaThumbnailEdits = source.audioMediaThumbnailEdits
                .incomingOnly(audioRefBySourceId),
            playlistThumbnailEdits = source.playlistThumbnailEdits
                .incomingOnly(playlistRefBySourceId),
            karaokePitches = source.karaokePitches
                .mapNotNull { pitch ->
                    val incoming = audioRefBySourceId[pitch.audioMediaId] as? MigrationRef.Incoming
                    incoming?.let { pitch.copy(audioMediaId = it.sourceId) }
                }
                .distinctBy { it.audioMediaId },
            steps = stepsToAdd(source, target, timeZone, today),
            requiredFiles = MigrationFiles.referencedBy(
                audioMedias = newAudioMedias,
                playlists = newPlaylists,
                thumbnailEdits = source.audioMediaThumbnailEdits.incomingOnly(audioRefBySourceId) +
                    source.playlistThumbnailEdits.incomingOnly(playlistRefBySourceId),
                melodyMaterials = melodyProjects.flatMap { it.project.score.materials } + melodyProjectFills.flatMap { it.layers }.map { it.material },
            ),
            playlistRefBySourceId = playlistRefBySourceId,
            listenEvents = source.listenEvents.map { event ->
                MigrationListenEventAddition(
                    startedAtMillis = event.startedAtMillis,
                    audioMedia = event.audioMediaId?.let { audioRefBySourceId[it] },
                    playlist = event.playlistId?.let { playlistRefBySourceId[it] },
                    listenedMillis = event.listenedMillis,
                    startReason = event.startReason,
                    isSecret = event.isSecret,
                )
            },
            answeredQuestions = source.answeredQuestions,
            passedTrainings = source.passedTrainings,
            earnedBadges = source.earnedBadges,
            customPractices = source.customPractices,
            melodyProjects = melodyProjects,
            melodyProjectFills = melodyProjectFills,
            keepsOriginalTime = keepsOriginalTime,
        )
    }

    /** 새로 들어오는 자리의 것만 남기고, 그 자리의 보내는 쪽 id 로 바꾼다. */
    private fun List<MigrationThumbnailEdit>.incomingOnly(
        refBySourceId: Map<Int, MigrationRef>,
    ): List<MigrationThumbnailEdit> = mapNotNull { edit ->
        val incoming = refBySourceId[edit.targetId] as? MigrationRef.Incoming
        incoming?.let { edit.copy(targetId = it.sourceId) }
    }.distinctBy { it.targetId }

    /**
     * 하루 걸음수는 그날 기록의 증가분을 더한다. 기준점이 다른 기록이 한 날에 섞이면 값이 부풀어, 날짜 단위로 한쪽만 쓴다.
     * 이 기기에 기록이 있는 날과, 걸음 측정을 켜는 순간 이 기기의 센서 값이 붙는 오늘은 이 기기 쪽이다.
     */
    private fun stepsToAdd(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        timeZone: TimeZone,
        today: LocalDate,
    ): List<MigrationStep> {
        fun dateAt(millis: Long) = Instant.fromEpochMilliseconds(millis).toLocalDateTime(timeZone).date
        // Android 는 하루 마감값을 다음 날 0시 정각에 적는다. 그 행은 앞날의 것이다.
        fun dateOf(step: MigrationStep) = dateAt(step.createdTimeMillis - 1)
        val targetDates = target.steps.map(::dateOf).toSet()
        val addedDates = source.steps.map(::dateOf).filter { it != today && it !in targetDates }.toSet()
        return source.steps.filter { dateOf(it) in addedDates }.map { step ->
            val isClosing = dateAt(step.createdTimeMillis) != dateOf(step)
            // 0시 정각은 다음 날의 첫 칸에도 읽힌다. 다음 날을 넣지 않으면 그날 기록과 기준이 섞이므로 앞날 안으로 당긴다.
            if (isClosing && dateAt(step.createdTimeMillis) !in addedDates) {
                step.copy(createdTimeMillis = step.createdTimeMillis - 1)
            } else {
                step
            }
        }
    }
}
