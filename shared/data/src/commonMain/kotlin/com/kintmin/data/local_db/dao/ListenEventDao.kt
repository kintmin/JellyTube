package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.AudioMediaListeningDto
import com.kintmin.data.local_db.model.ListenEventEntity
import com.kintmin.data.local_db.model.ListenRecordDto
import com.kintmin.data.local_db.model.ListenSummaryDto
import com.kintmin.data.local_db.model.ListenedAudioMediaDto
import com.kintmin.data.local_db.model.ListenedPlaylistDto
import kotlinx.coroutines.flow.Flow

/**
 * 읽는 질의는 [getAudioMediaListeningFlow] 를 빼고 모두 비밀이 아닌 기록만 본다. 비밀 곡의 기록은 곡이
 * 비밀로 드나드는 순간 [setSecret] · [releaseFromSecret] 이 옮겨 두므로 읽는 자리에서 곡을 다시 대조하지 않는다.
 */
@Dao
interface ListenEventDao {

    /** 시각이 겹치면 -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoringExisting(entity: ListenEventEntity): Long

    /** 시각이 겹쳐 넣지 않은 자리는 -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringExisting(entities: List<ListenEventEntity>): List<Long>

    /**
     * 곡 없이 들어와 있던 기록에 뒤늦게 온 곡을 잇는다. 플레이리스트 칸은 채우지 않는다 —
     * 비밀에서 풀리며 일부러 비운 칸을 되살리면 일반 통계에 비밀 플레이리스트 이름이 뜬다.
     */
    @Query("UPDATE LISTEN_EVENT SET audioMediaId = :audioMediaId WHERE startedAt = :startedAt AND audioMediaId IS NULL")
    suspend fun fillMissingAudioMedia(startedAt: Long, audioMediaId: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM AUDIO_MEDIA WHERE id = :audioMediaId)")
    suspend fun existsAudioMedia(audioMediaId: Int): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM PLAYLIST WHERE id = :playlistId)")
    suspend fun existsPlaylist(playlistId: Int): Boolean

    @Query(
        """
SELECT EXISTS(
    SELECT 1 FROM PLAYLIST_TRACK
    WHERE audioMediaId = :audioMediaId
        AND playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'SECRET_TOTAL')
)
"""
    )
    suspend fun isSecretAudioMedia(audioMediaId: Int): Boolean

    /**
     * 30초를 채우는 사이에 곡이 지워졌으면 적지 않고 null 을 돌려준다. 사라진 플레이리스트는 비워 적는다.
     * 같은 ms 에 이미 기록이 있으면 1ms 씩 미뤄 적는다 — 벽시계가 뒤로 갔거나 이전으로 들어온 기록과 겹친 경우다.
     */
    @Transaction
    suspend fun insertNew(
        audioMediaId: Int,
        playlistId: Int?,
        startedAt: Long,
        listenedMs: Long,
        startReason: String,
    ): ListenEventEntity? {
        if (!existsAudioMedia(audioMediaId)) return null
        var entity = ListenEventEntity(
            audioMediaId = audioMediaId,
            playlistId = playlistId?.takeIf { existsPlaylist(it) },
            startedAt = startedAt,
            listenedMs = listenedMs,
            startReason = startReason,
            isSecret = isSecretAudioMedia(audioMediaId),
        )
        while (true) {
            val id = insertIgnoringExisting(entity)
            if (id != -1L) return entity.copy(id = id)
            entity = entity.copy(startedAt = entity.startedAt + 1)
        }
    }

    /** 누적값만 받으므로 줄어드는 값은 적지 않는다. [startedAt] 까지 맞추는 것은 이전으로 행이 바뀐 경우를 막기 위해서다. */
    @Query("UPDATE LISTEN_EVENT SET listenedMs = :listenedMs WHERE id = :id AND startedAt = :startedAt AND listenedMs < :listenedMs")
    suspend fun updateListened(id: Long, startedAt: Long, listenedMs: Long)

    @Query("UPDATE LISTEN_EVENT SET isSecret = 1 WHERE audioMediaId IN (:audioMediaIdList)")
    suspend fun setSecret(audioMediaIdList: List<Int>)

    /** 비밀 플레이리스트로 들었던 기록은 플레이리스트 칸을 비운다. 남기면 일반 통계에 비밀 플레이리스트 이름이 뜬다. */
    @Query(
        """
UPDATE LISTEN_EVENT
SET isSecret = 0,
    playlistId = CASE
        WHEN playlistId IN (SELECT id FROM PLAYLIST WHERE type IN ('SECRET', 'SECRET_FAVORITE', 'SECRET_TOTAL')) THEN NULL
        ELSE playlistId
    END
WHERE audioMediaId IN (:audioMediaIdList)
"""
    )
    suspend fun releaseFromSecret(audioMediaIdList: List<Int>)

    /** 이전·복원으로 들어온 기록을 이 기기의 비밀 곡 기준으로 다시 가른다. */
    @Query(
        """
UPDATE LISTEN_EVENT
SET isSecret = audioMediaId IN (
    SELECT audioMediaId FROM PLAYLIST_TRACK
    WHERE playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'SECRET_TOTAL')
)
WHERE audioMediaId IS NOT NULL
"""
    )
    suspend fun resyncSecret()

    @Query("SELECT * FROM LISTEN_EVENT")
    suspend fun getAll(): List<ListenEventEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM LISTEN_EVENT WHERE isSecret = 0)")
    fun hasAnyRecordFlow(): Flow<Boolean>

    @Query(
        """
SELECT COALESCE(SUM(listenedMs), 0) AS listenedMs,
    COUNT(*) AS playCount,
    COUNT(DISTINCT audioMediaId) AS audioMediaCount
FROM LISTEN_EVENT
WHERE isSecret = 0 AND startedAt >= :startMillis AND startedAt < :endMillis
"""
    )
    fun getSummaryFlow(startMillis: Long, endMillis: Long): Flow<ListenSummaryDto>

    @Query(
        """
SELECT a.*, COUNT(*) AS playCount, MAX(e.startedAt) AS lastStartedAt
FROM LISTEN_EVENT e JOIN AUDIO_MEDIA a ON a.id = e.audioMediaId
WHERE e.isSecret = 0 AND e.startedAt >= :startMillis AND e.startedAt < :endMillis
GROUP BY e.audioMediaId
ORDER BY playCount DESC, SUM(e.listenedMs) DESC
LIMIT :limit
"""
    )
    fun getTopAudioMediaListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedAudioMediaDto>>

    @Query(
        """
SELECT a.*, COUNT(*) AS playCount, MAX(e.startedAt) AS lastStartedAt
FROM LISTEN_EVENT e JOIN AUDIO_MEDIA a ON a.id = e.audioMediaId
WHERE e.isSecret = 0
GROUP BY e.audioMediaId
HAVING MAX(e.startedAt) < :beforeMillis
ORDER BY lastStartedAt DESC
"""
    )
    fun getStaleAudioMediaListFlow(beforeMillis: Long): Flow<List<ListenedAudioMediaDto>>

    @Query(
        """
SELECT a.*
FROM AUDIO_MEDIA a JOIN PLAYLIST_TRACK t ON t.audioMediaId = a.id
WHERE t.playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'TOTAL')
    AND NOT EXISTS (SELECT 1 FROM LISTEN_EVENT e WHERE e.audioMediaId = a.id)
ORDER BY a.rawCreatedTime DESC, a.id DESC
"""
    )
    fun getUnheardAudioMediaListFlow(): Flow<List<AudioMediaEntity>>

    @Query(
        """
SELECT p.*, SUM(e.listenedMs) AS listenedMs, COUNT(*) AS playCount
FROM LISTEN_EVENT e JOIN PLAYLIST p ON p.id = e.playlistId
WHERE e.isSecret = 0 AND e.startedAt >= :startMillis AND e.startedAt < :endMillis
GROUP BY e.playlistId
ORDER BY listenedMs DESC
LIMIT :limit
"""
    )
    fun getTopPlaylistListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedPlaylistDto>>

    @Query(
        """
SELECT startedAt, playlistId, listenedMs
FROM LISTEN_EVENT
WHERE isSecret = 0 AND startedAt >= :startMillis AND startedAt < :endMillis
"""
    )
    fun getRecordListFlow(startMillis: Long, endMillis: Long): Flow<List<ListenRecordDto>>

    /** 곡 하나의 기록이라 비밀 곡도 센다 — 그 곡에 닿았다면 비밀모드가 켜져 있다. */
    @Query(
        """
SELECT COALESCE(SUM(listenedMs), 0) AS listenedMs, COUNT(*) AS playCount
FROM LISTEN_EVENT
WHERE audioMediaId = :audioMediaId
"""
    )
    fun getAudioMediaListeningFlow(audioMediaId: Int): Flow<AudioMediaListeningDto>
}
