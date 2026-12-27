package com.kintmin.domain.ear_training.repository

import com.kintmin.domain.ear_training.model.PassedTraining
import kotlinx.coroutines.flow.Flow

interface PassedTrainingRepository {

    suspend fun insert(passedTraining: PassedTraining): Result<Unit>

    fun getPassedTrainingListFlow(): Flow<List<PassedTraining>>
}
