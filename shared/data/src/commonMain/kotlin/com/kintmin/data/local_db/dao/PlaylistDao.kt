package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kintmin.data.local_db.model.PlaylistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Insert
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("SELECT * FROM PLAYLIST WHERE id = :id")
    suspend fun getPlaylistById(id: Int): PlaylistEntity

    @Query("SELECT type FROM PLAYLIST WHERE id = :id")
    suspend fun getTypeById(id: Int): String?

    @Query("SELECT id FROM PLAYLIST WHERE type = :type LIMIT 1")
    suspend fun getPlaylistIdByType(type: String): Int?

    @Query("SELECT COALESCE(MAX(sequence), 0) FROM PLAYLIST")
    suspend fun getMaxSequence(): Int

    // 정렬하지 않았다면 sequence가 0이기 때문에 id 조건 필요
    @Query("SELECT * FROM PLAYLIST WHERE type NOT LIKE 'SECRET%' ORDER BY sequence, id")
    fun getGeneralPlaylistListFlow(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM PLAYLIST WHERE type LIKE 'SECRET%' ORDER BY sequence, id")
    fun getSecretPlaylistListFlow(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM PLAYLIST ORDER BY sequence, id")
    suspend fun getAll(): List<PlaylistEntity>

    @Query("SELECT * FROM PLAYLIST WHERE id = :id")
    fun getPlaylistFlow(id: Int): Flow<PlaylistEntity?>

    @Query("""
UPDATE PLAYLIST
SET 
    name = COALESCE(:name, name),
    description = COALESCE(:description, description),
    audioMediaCount = COALESCE(:audioMediaCount, audioMediaCount),
    rawPlayTimeDuration = COALESCE(:rawPlayTimeDuration, rawPlayTimeDuration),
    imageFileNameWithExt = COALESCE(:imageFileNameWithExt, imageFileNameWithExt)
WHERE id = :id
""")
    suspend fun updatePlaylist(
        id: Int,
        name: String? = null,
        description: String? = null,
        audioMediaCount: Int? = null,
        rawPlayTimeDuration: Long? = null,
        imageFileNameWithExt: String? = null,
    ): Int

    @Query("UPDATE PLAYLIST SET sequence = :sequence WHERE id = :id")
    suspend fun updateSequence(id: Int, sequence: Int)

    @Query("DELETE FROM PLAYLIST WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("UPDATE PLAYLIST SET imageFileNameWithExt = null WHERE id = :id")
    suspend fun deletePlaylistImage(id: Int)

    @Query("UPDATE PLAYLIST SET imageFileNameWithExt = :imageFileNameWithExt, isCustomImage = :isCustomImage WHERE id = :id")
    suspend fun updatePlaylistImage(id: Int, imageFileNameWithExt: String?, isCustomImage: Boolean)
}