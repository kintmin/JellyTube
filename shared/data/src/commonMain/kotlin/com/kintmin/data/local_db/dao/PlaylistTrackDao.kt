package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_db.model.PlaylistTrackEntity
import com.kintmin.data.local_db.model.PlaylistTrackFullDto
import com.kintmin.data.local_db.model.PlaylistTrackWithMediaDto
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistTrackDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrackList(entities: List<PlaylistTrackEntity>)

    @Transaction
    @Query("SELECT * FROM PLAYLIST_TRACK WHERE playlistId = :playlistId ORDER BY sequence")
    fun getPlaylistTrackWithMediaListFlow(playlistId: Int): Flow<List<PlaylistTrackWithMediaDto>>

    @Transaction
    @Query("SELECT * FROM PLAYLIST_TRACK WHERE playlistId = :playlistId AND audioMediaId = :audioMediaId")
    fun getPlaylistTrackFullFlow(playlistId: Int, audioMediaId: Int): Flow<PlaylistTrackFullDto?>

    /**
     * withTransaction 에서 실행하기 위해 Dto지만 Transaction 없이 값을 가져온다
     */
    @Query("SELECT * FROM PLAYLIST_TRACK WHERE playlistId = :playlistId ORDER BY sequence LIMIT 1")
    suspend fun getFirstAudioMediaWithNoLock(playlistId: Int): PlaylistTrackFullDto

    @Query("SELECT playlistId FROM PLAYLIST_TRACK WHERE audioMediaId = :audioMediaId")
    fun getPlaylistIdListFlow(audioMediaId: Int): Flow<List<Int>>

    @Query("SELECT playlistId FROM PLAYLIST_TRACK WHERE audioMediaId = :audioMediaId")
    suspend fun getLinkedPlaylistIdList(audioMediaId: Int): List<Int>

    // 비밀 곡의 정의는 "비밀 전체" 에 담긴 것이다 — 일반 곡이 "전체" 에 담긴 것과 같은 자리다.
    @Query("SELECT audioMediaId FROM PLAYLIST_TRACK WHERE playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'SECRET_TOTAL')")
    fun getSecretAudioMediaIdListFlow(): Flow<List<Int>>

    // 드러난 곡은 늘 내 플레이리스트나 프로젝트 곡, 미분류 중 한쪽에 있다. 나머지 시스템 플레이리스트는 분류가 아니다.
    @Query(
        """
SELECT PLAYLIST.*
FROM PLAYLIST_TRACK
JOIN PLAYLIST ON PLAYLIST.id = PLAYLIST_TRACK.playlistId
WHERE PLAYLIST_TRACK.audioMediaId = :audioMediaId
    AND PLAYLIST.type IN ('USER', 'MELODY', 'UNCATEGORIZED')
ORDER BY PLAYLIST_TRACK.rawCreatedTime
LIMIT 1
"""
    )
    suspend fun getFirstLandedPlaylist(audioMediaId: Int): PlaylistEntity?

    @Query("SELECT * FROM PLAYLIST_TRACK")
    suspend fun getAll(): List<PlaylistTrackEntity>

    @Query("SELECT audioMediaId FROM PLAYLIST_TRACK WHERE playlistId = :playlistId")
    suspend fun getLinkedAudioMediaIdList(playlistId: Int): List<Int>

    @Query("SELECT COUNT(*) FROM PLAYLIST_TRACK WHERE playlistId = :playlistId")
    suspend fun getPlaylistTrackCount(playlistId: Int): Int

    @Query("SELECT COALESCE(MAX(sequence), 0) FROM PLAYLIST_TRACK WHERE playlistId = :playlistId")
    suspend fun getMaxSequence(playlistId: Int): Int

    @Query("UPDATE PLAYLIST_TRACK SET sequence = sequence + :offset WHERE playlistId = :playlistId")
    suspend fun increaseSequenceAll(playlistId: Int, offset: Int)

    @Query(
        """
UPDATE PLAYLIST_TRACK
SET sequence = (CASE
    WHEN audioMediaId = :audioMediaId THEN :newSequence
    WHEN :newSequence < :oldSequence AND sequence BETWEEN :newSequence AND (:oldSequence - 1) THEN sequence + 1
    WHEN :newSequence > :oldSequence AND sequence BETWEEN (:oldSequence + 1) AND :newSequence THEN sequence - 1
    ELSE sequence
END)
WHERE playlistId = :playlistId
"""
    )
    suspend fun updateSequence(playlistId: Int, audioMediaId: Int, oldSequence: Int, newSequence: Int)

    @Query("UPDATE PLAYLIST_TRACK SET sequence = :sequence WHERE playlistId = :playlistId AND audioMediaId = :audioMediaId")
    suspend fun setSequence(playlistId: Int, audioMediaId: Int, sequence: Int)

    @Query("DELETE FROM PLAYLIST_TRACK WHERE playlistId = :playlistId AND audioMediaId IN (:audioMediaIdList)")
    suspend fun deletePlaylistTracks(playlistId: Int, audioMediaIdList: List<Int>)

    @Query("DELETE FROM PLAYLIST_TRACK WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTrackByPlaylistId(playlistId: Int)
}
