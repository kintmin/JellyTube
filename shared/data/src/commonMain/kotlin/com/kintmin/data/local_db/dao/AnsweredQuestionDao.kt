package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AnsweredSessionDto
import kotlinx.coroutines.flow.Flow

@Dao
interface AnsweredQuestionDao {

    @Query("SELECT * FROM ANSWERED_QUESTION")
    suspend fun getAll(): List<AnsweredQuestionEntity>

    @Query(
        """
SELECT MIN(mode) AS mode, MIN(lesson) AS lesson, SUM(answer = chosen) AS correctCount
FROM ANSWERED_QUESTION
GROUP BY sessionStartedAt
"""
    )
    fun getSessionListFlow(): Flow<List<AnsweredSessionDto>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringExisting(entities: List<AnsweredQuestionEntity>)
}
