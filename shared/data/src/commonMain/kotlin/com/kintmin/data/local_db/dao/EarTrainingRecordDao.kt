package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AnsweredSessionDto
import com.kintmin.data.local_db.model.PassedTrainingEntity
import kotlinx.coroutines.flow.Flow

/** 뮤직랩의 기록. 테이블은 둘이지만 한 줄씩 더하기만 하고 고치지 않는 것이 같아 한 자리에 둔다. */
@Dao
interface EarTrainingRecordDao {

    @Query("SELECT * FROM ANSWERED_QUESTION")
    suspend fun getAllAnsweredQuestions(): List<AnsweredQuestionEntity>

    @Query("SELECT * FROM ANSWERED_QUESTION WHERE answer != chosen")
    fun getWrongAnswerListFlow(): Flow<List<AnsweredQuestionEntity>>

    @Query(
        """
SELECT
    sessionStartedAt,
    MIN(mode) AS mode,
    MIN(lesson) AS lesson,
    COUNT(*) AS questionCount,
    SUM(answer = chosen) AS correctCount
FROM ANSWERED_QUESTION
GROUP BY sessionStartedAt
"""
    )
    fun getSessionListFlow(): Flow<List<AnsweredSessionDto>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewAnsweredQuestions(entities: List<AnsweredQuestionEntity>)

    @Query("SELECT * FROM PASSED_TRAINING")
    suspend fun getAllPassedTrainings(): List<PassedTrainingEntity>

    @Query("SELECT * FROM PASSED_TRAINING")
    fun getPassedTrainingListFlow(): Flow<List<PassedTrainingEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewPassedTrainings(entities: List<PassedTrainingEntity>)
}
