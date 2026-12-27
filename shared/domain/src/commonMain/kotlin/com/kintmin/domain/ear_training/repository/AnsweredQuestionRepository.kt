package com.kintmin.domain.ear_training.repository

import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.WrongAnswer
import kotlinx.coroutines.flow.Flow

interface AnsweredQuestionRepository {

    suspend fun insert(question: AnsweredQuestion): Result<Unit>

    fun getAnsweredSessionListFlow(): Flow<List<AnsweredSession>>
    fun getLongestHitStreakFlow(modes: Set<EarTrainingMode>): Flow<Int>

    fun getWrongAnswerListFlow(): Flow<List<WrongAnswer>>
    fun getChoiceAnswerListFlow(sinceMillis: Long): Flow<List<ChoiceAnswer>>
}
