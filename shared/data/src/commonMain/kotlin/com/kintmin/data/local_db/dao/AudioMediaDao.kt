package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.AudioMediaWithSecretDto
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioMediaDao {

    @Insert
    suspend fun insertAudioMedia(entity: AudioMediaEntity): Long

    @Query("SELECT * FROM AUDIO_MEDIA WHERE id = :id")
    suspend fun getDataById(id: Int): AudioMediaEntity

    @Query("SELECT * FROM AUDIO_MEDIA WHERE source = :source")
    suspend fun getDataBySource(source: String): AudioMediaEntity

    @Query("SELECT * FROM AUDIO_MEDIA WHERE source = :source LIMIT 1")
    suspend fun findBySource(source: String): AudioMediaEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM AUDIO_MEDIA WHERE deviceAudioUri = :uri)")
    suspend fun existsByDeviceAudioUri(uri: String): Boolean

    @Query("SELECT * FROM AUDIO_MEDIA WHERE deviceAudioSha256 = :sha256 LIMIT 1")
    suspend fun findByDeviceAudioSha256(sha256: String): AudioMediaEntity?

    @Query("UPDATE AUDIO_MEDIA SET deviceAudioUri = :uri, audioUnavailableTime = NULL WHERE id = :id")
    suspend fun relinkDeviceAudio(id: Int, uri: String)

    /** 앱 파일이 그대로일 때만 바꾼다. 바뀐 행 수가 0 이면 앱 파일을 지우지 않는다. */
    @Query(
        """
        UPDATE AUDIO_MEDIA SET audioFileNameWithExt = NULL, deviceAudioUri = :uri, deviceAudioSha256 = :sha256,
            audioUnavailableTime = NULL
        WHERE id = :id AND audioFileNameWithExt = :audioFileNameWithExt
        """
    )
    suspend fun moveAudioToDevice(id: Int, audioFileNameWithExt: String, uri: String, sha256: String): Int

    @Query("UPDATE AUDIO_MEDIA SET audioUnavailableTime = :time WHERE id = :id AND deviceAudioUri IS NOT NULL AND audioUnavailableTime IS NULL")
    suspend fun markAudioUnavailable(id: Int, time: Long)

    // 곡이 바뀔 때마다 불린다. 바뀌는 행이 없으면 Room 이 곡 목록을 다시 읽지 않는다.
    @Query("UPDATE AUDIO_MEDIA SET audioUnavailableTime = NULL WHERE id = :id AND audioUnavailableTime IS NOT NULL")
    suspend fun clearAudioUnavailable(id: Int)

    // 일반과 비밀을 한 쿼리로 읽는다. 따로 관찰하면 곡이 옮겨 가는 사이 한 곡이 양쪽에 겹치거나 빠진다.
    @Query("SELECT *, id IN ($SECRET_AUDIO_MEDIA_IDS) AS isSecret FROM AUDIO_MEDIA")
    fun getAudioMediaWithSecretListFlow(): Flow<List<AudioMediaWithSecretDto>>

    @Query("SELECT *, id IN ($SECRET_AUDIO_MEDIA_IDS) AS isSecret FROM AUDIO_MEDIA WHERE id = :id")
    fun getAudioMediaWithSecretFlow(id: Int): Flow<AudioMediaWithSecretDto?>

    @Query("SELECT * FROM AUDIO_MEDIA")
    suspend fun getAll(): List<AudioMediaEntity>

    @Query("SELECT * FROM AUDIO_MEDIA WHERE id NOT IN (SELECT audioMediaId FROM PLAYLIST_TRACK)")
    suspend fun getOrphanAudioMediaList(): List<AudioMediaEntity>

    /**
     * 편집본이 있는 음원은 편집본 길이가 실제 재생 길이다.
     */
    @Query(
        """
SELECT COALESCE(SUM(COALESCE(editedAudioDurationSeconds, rawAudioDurationSeconds)), 0)
FROM AUDIO_MEDIA
WHERE id IN (:idList)
    """
    )
    suspend fun getTotalAudioDuration(idList: List<Int>): Long

    @Query(
        """
UPDATE AUDIO_MEDIA
SET
    name = COALESCE(:name, name),
    artist = COALESCE(:artist, artist),
    description = COALESCE(:description, description),
    lyricFileNameWithExt = COALESCE(:lyricFileNameWithExt, lyricFileNameWithExt)
WHERE id = :id
"""
    )
    suspend fun updateAudioMedia(
        id: Int,
        name: String? = null,
        artist: String? = null,
        description: String? = null,
        lyricFileNameWithExt: String? = null,
    )

    @Query("UPDATE AUDIO_MEDIA SET customImageFileNameWithExt = :customImageFileNameWithExt WHERE id = :id")
    suspend fun applyCustomImage(id: Int, customImageFileNameWithExt: String)

    /** 고른 썸네일을 떼어 정본으로 되돌린다. */
    @Query("UPDATE AUDIO_MEDIA SET customImageFileNameWithExt = NULL WHERE id = :id")
    suspend fun clearCustomImage(id: Int)

    /** 정본을 다시 정한다. 고른 썸네일이 가리면 바꾼 것이 보이지 않으므로 같이 뗀다. */
    @Query(
        """
UPDATE AUDIO_MEDIA
SET
    imageFileNameWithExt = :imageFileNameWithExt,
    customImageFileNameWithExt = NULL
WHERE id = :id
"""
    )
    suspend fun replaceImage(id: Int, imageFileNameWithExt: String)

    @Query("UPDATE AUDIO_MEDIA SET lyricFileNameWithExt = NULL, lyricsEditedTime = NULL WHERE id = :id")
    suspend fun clearLyricFile(id: Int)

    /** 편집본을 연결한다. 두 컬럼은 항상 같이 채운다. */
    @Query(
        """
UPDATE AUDIO_MEDIA
SET
    editedAudioFileNameWithExt = :editedAudioFileNameWithExt,
    editedAudioDurationSeconds = :editedAudioDurationSeconds,
    audioEditedTime = :audioEditedTime
WHERE id = :id
"""
    )
    suspend fun applyEditedAudio(
        id: Int,
        editedAudioFileNameWithExt: String,
        editedAudioDurationSeconds: Long,
        audioEditedTime: Long,
    )

    /** 편집본 연결을 해제해 원본으로 되돌린다. 두 컬럼은 항상 같이 비운다. */
    @Query(
        """
UPDATE AUDIO_MEDIA
SET
    editedAudioFileNameWithExt = NULL,
    editedAudioDurationSeconds = NULL,
    audioEditedTime = NULL
WHERE id = :id
"""
    )
    suspend fun clearEditedAudio(id: Int)

    /** 원본 소리를 앱이 가진 새 파일로 바꾼다. 옛 소리에서 나온 편집본과 기기 원본 연결도 함께 비운다. */
    @Query(
        """
UPDATE AUDIO_MEDIA
SET
    audioFileNameWithExt = :audioFileNameWithExt,
    rawAudioDurationSeconds = :audioDurationSeconds,
    editedAudioFileNameWithExt = NULL,
    editedAudioDurationSeconds = NULL,
    audioEditedTime = NULL,
    deviceAudioUri = NULL,
    deviceAudioSha256 = NULL,
    audioUnavailableTime = NULL
WHERE id = :id
"""
    )
    suspend fun replaceAudio(id: Int, audioFileNameWithExt: String, audioDurationSeconds: Long)

    @Query("UPDATE AUDIO_MEDIA SET lyricsEditedTime = :lyricsEditedTime WHERE id = :id")
    suspend fun updateLyricsEditedTime(id: Int, lyricsEditedTime: Long)

    @Query("UPDATE AUDIO_MEDIA SET audioEditedTime = :audioEditedTime WHERE id = :id")
    suspend fun updateAudioEditedTime(id: Int, audioEditedTime: Long)

    /** 편집 문서를 지울 때는 null 로 비운다. */
    @Query("UPDATE AUDIO_MEDIA SET thumbnailEditedTime = :thumbnailEditedTime WHERE id = :id")
    suspend fun updateThumbnailEditedTime(id: Int, thumbnailEditedTime: Long?)

    // '전체' 에 담긴 곡만 본다. 비밀 곡은 '비밀 전체' 로 옮겨져 있어 저절로 빠진다.
    @Query(
        """
SELECT AUDIO_MEDIA.*
FROM AUDIO_MEDIA
JOIN PLAYLIST_TRACK ON PLAYLIST_TRACK.audioMediaId = AUDIO_MEDIA.id
WHERE PLAYLIST_TRACK.playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'TOTAL')
ORDER BY AUDIO_MEDIA.rawCreatedTime DESC
LIMIT :limit
"""
    )
    fun getRecentlyAddedListFlow(limit: Int): Flow<List<AudioMediaEntity>>

    @Query(
        """
SELECT AUDIO_MEDIA.*
FROM AUDIO_MEDIA
JOIN PLAYLIST_TRACK ON PLAYLIST_TRACK.audioMediaId = AUDIO_MEDIA.id
WHERE PLAYLIST_TRACK.playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'TOTAL')
    AND AUDIO_MEDIA.lyricsEditedTime >= :since
ORDER BY AUDIO_MEDIA.lyricsEditedTime DESC
LIMIT :limit
"""
    )
    fun getRecentlyLyricsEditedListFlow(since: Long, limit: Int): Flow<List<AudioMediaEntity>>

    @Query(
        """
SELECT AUDIO_MEDIA.*
FROM AUDIO_MEDIA
JOIN PLAYLIST_TRACK ON PLAYLIST_TRACK.audioMediaId = AUDIO_MEDIA.id
WHERE PLAYLIST_TRACK.playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'TOTAL')
    AND AUDIO_MEDIA.audioEditedTime >= :since
ORDER BY AUDIO_MEDIA.audioEditedTime DESC
LIMIT :limit
"""
    )
    fun getRecentlyAudioEditedListFlow(since: Long, limit: Int): Flow<List<AudioMediaEntity>>

    @Query(
        """
SELECT AUDIO_MEDIA.*
FROM AUDIO_MEDIA
JOIN PLAYLIST_TRACK ON PLAYLIST_TRACK.audioMediaId = AUDIO_MEDIA.id
WHERE PLAYLIST_TRACK.playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'TOTAL')
    AND AUDIO_MEDIA.thumbnailEditedTime >= :since
ORDER BY AUDIO_MEDIA.thumbnailEditedTime DESC
LIMIT :limit
"""
    )
    fun getRecentlyThumbnailEditedListFlow(since: Long, limit: Int): Flow<List<AudioMediaEntity>>

    @Query("UPDATE AUDIO_MEDIA SET tjKaraokeNumber = :tjKaraokeNumber WHERE id = :id")
    suspend fun updateKaraokeNumber(id: Int, tjKaraokeNumber: String)

    @Query("UPDATE AUDIO_MEDIA SET tjKaraokeNumber = NULL WHERE id = :id")
    suspend fun clearKaraokeNumber(id: Int)

    @Query("SELECT id FROM AUDIO_MEDIA WHERE tjKaraokeNumber IS NOT NULL ORDER BY rawCreatedTime, id")
    suspend fun getKaraokeNumberedIdList(): List<Int>

    @Query("SELECT id FROM AUDIO_MEDIA WHERE id IN (:idList) AND tjKaraokeNumber IS NOT NULL")
    suspend fun filterKaraokeNumbered(idList: List<Int>): List<Int>

    @Query("DELETE FROM AUDIO_MEDIA WHERE id = :id")
    suspend fun deleteById(id: Int)
}
// 곡에는 비밀 칸이 없다. '비밀 전체' 에 담겨 있으면 비밀 곡이다.
internal const val SECRET_AUDIO_MEDIA_IDS =
    "SELECT audioMediaId FROM PLAYLIST_TRACK WHERE playlistId IN (SELECT id FROM PLAYLIST WHERE type = 'SECRET_TOTAL')"
