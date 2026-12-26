package com.kintmin.data.local_db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kintmin.data.local_db.model.AnsweredQuestionEntity

@Dao
interface AnsweredQuestionDao {

    @Query("SELECT * FROM ANSWERED_QUESTION")
    suspend fun getAll(): List<AnsweredQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringExisting(entities: List<AnsweredQuestionEntity>)
}
