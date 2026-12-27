package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.kintmin.data.local_db.model.CustomPracticeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomPracticeDao {

    @Query("SELECT * FROM CUSTOM_PRACTICE ORDER BY createdAt")
    fun getListFlow(): Flow<List<CustomPracticeEntity>>

    @Query("SELECT * FROM CUSTOM_PRACTICE")
    suspend fun getAll(): List<CustomPracticeEntity>

    @Upsert
    suspend fun upsert(entity: CustomPracticeEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(entities: List<CustomPracticeEntity>)

    @Query("DELETE FROM CUSTOM_PRACTICE WHERE createdAt = :createdAt")
    suspend fun deleteByCreatedAt(createdAt: Long)
}
