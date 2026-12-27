package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AnsweredSessionDto
import com.kintmin.data.local_db.model.EarnedBadgeEntity
import com.kintmin.data.local_db.model.PassedTrainingEntity
import kotlinx.coroutines.flow.Flow

/** 뮤직랩의 기록. 테이블은 셋이지만 한 줄씩 더하기만 하고 고치지 않는 것이 같아 한 자리에 둔다. */
@Dao
interface EarTrainingRecordDao {

    @Query("SELECT * FROM ANSWERED_QUESTION")
    suspend fun getAllAnsweredQuestions(): List<AnsweredQuestionEntity>

    // 과가 없는 직접 만든 연습에서 틀린 것은 오답노트에 모으지 않는다.
    @Query("SELECT * FROM ANSWERED_QUESTION WHERE answer != chosen AND lesson IS NOT NULL")
    fun getWrongAnswerListFlow(): Flow<List<AnsweredQuestionEntity>>

    /** 하나를 고르는 문제에 답한 것. 여럿을 고르거나 칸을 채우는 문제에는 보기가 없다. */
    @Query("SELECT * FROM ANSWERED_QUESTION WHERE answeredAt >= :since AND choices != ''")
    fun getChoiceAnswerListFlow(since: Long): Flow<List<AnsweredQuestionEntity>>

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

    /** 한 판에서 틀리지 않고 이어 맞힌 가장 긴 수. 한 판에서 앞에 틀린 수가 같으면 이어 맞힌 것이다. 답한 것이 없으면 null 이다. */
    @Query(
        """
SELECT MAX(hitCount) FROM (
    SELECT SUM(answer = chosen) AS hitCount
    FROM (
        SELECT
            sessionStartedAt,
            answer,
            chosen,
            SUM(answer != chosen) OVER (PARTITION BY sessionStartedAt ORDER BY answeredAt) AS missCount
        FROM ANSWERED_QUESTION
        WHERE mode IN (:modes)
    )
    GROUP BY sessionStartedAt, missCount
)
"""
    )
    fun getLongestHitStreakFlow(modes: List<String>): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewAnsweredQuestions(entities: List<AnsweredQuestionEntity>)

    @Query("SELECT * FROM PASSED_TRAINING")
    suspend fun getAllPassedTrainings(): List<PassedTrainingEntity>

    @Query("SELECT * FROM PASSED_TRAINING")
    fun getPassedTrainingListFlow(): Flow<List<PassedTrainingEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewPassedTrainings(entities: List<PassedTrainingEntity>)

    @Query("SELECT * FROM EARNED_BADGE")
    suspend fun getAllEarnedBadges(): List<EarnedBadgeEntity>

    @Query("SELECT * FROM EARNED_BADGE")
    fun getEarnedBadgeListFlow(): Flow<List<EarnedBadgeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewEarnedBadges(entities: List<EarnedBadgeEntity>)
}
