package com.kintmin.domain.ear_training.repository

import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.AnsweredSession
import kotlinx.coroutines.flow.Flow

interface AnsweredQuestionRepository {

    suspend fun insert(question: AnsweredQuestion): Result<Unit>

    fun getAnsweredSessionListFlow(): Flow<List<AnsweredSession>>
}
