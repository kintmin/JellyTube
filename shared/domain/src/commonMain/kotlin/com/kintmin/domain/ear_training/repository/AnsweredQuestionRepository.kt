package com.kintmin.domain.ear_training.repository

import com.kintmin.domain.ear_training.model.AnsweredQuestion

interface AnsweredQuestionRepository {

    suspend fun insert(question: AnsweredQuestion): Result<Unit>
}
