package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.MelodyProjectSummaryDto
import kotlinx.coroutines.flow.Flow

@Dao
interface MelodyProjectDao {

    // 비밀 곡이 된 완성곡의 프로젝트는 드러난 자리에 나오면 안 된다.
    @Query(
        """
SELECT id, name, changedTime, savedTime, audioMediaId FROM MELODY_PROJECT
WHERE audioMediaId IS NULL OR audioMediaId NOT IN ($SECRET_AUDIO_MEDIA_IDS)
ORDER BY changedTime DESC
"""
    )
    fun getVisibleListFlow(): Flow<List<MelodyProjectSummaryDto>>

    @Query("SELECT * FROM MELODY_PROJECT WHERE id = :id")
    fun getByIdFlow(id: Int): Flow<MelodyProjectEntity?>

    @Query("SELECT * FROM MELODY_PROJECT WHERE id = :id")
    suspend fun getById(id: Int): MelodyProjectEntity?

    @Query("SELECT * FROM MELODY_PROJECT WHERE audioMediaId IS NOT NULL")
    fun getLinkedListFlow(): Flow<List<MelodyProjectEntity>>

    @Query("SELECT * FROM MELODY_PROJECT")
    suspend fun getAll(): List<MelodyProjectEntity>

    @Insert
    suspend fun insert(entity: MelodyProjectEntity): Long

    @Query("UPDATE MELODY_PROJECT SET scoreJson = :scoreJson, changedTime = :now WHERE id = :id AND scoreJson != :scoreJson")
    suspend fun updateScore(id: Int, scoreJson: String, now: Long)

    @Query("UPDATE MELODY_PROJECT SET name = :name, changedTime = :now WHERE id = :id AND name != :name")
    suspend fun updateName(id: Int, name: String, now: Long)

    @Query("UPDATE MELODY_PROJECT SET audioMediaId = :audioMediaId, savedTime = :savedTime WHERE id = :id")
    suspend fun updateSaved(id: Int, audioMediaId: Int, savedTime: Long)

    /** 끊긴 자리를 잇는 것은 사용자가 고친 것이 아니라 바꾼 시각을 옮기지 않는다. */
    @Query("UPDATE MELODY_PROJECT SET scoreJson = :scoreJson, audioMediaId = :audioMediaId, savedTime = :savedTime WHERE id = :id")
    suspend fun updateLinks(id: Int, scoreJson: String, audioMediaId: Int?, savedTime: Long?)

    @Query("DELETE FROM MELODY_PROJECT WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM MELODY_PROJECT WHERE audioMediaId = :audioMediaId")
    suspend fun deleteByAudioMediaId(audioMediaId: Int)
}
