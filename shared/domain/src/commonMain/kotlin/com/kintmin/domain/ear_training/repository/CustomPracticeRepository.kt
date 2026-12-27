package com.kintmin.domain.ear_training.repository

import com.kintmin.domain.ear_training.model.CustomPractice
import kotlinx.coroutines.flow.Flow

interface CustomPracticeRepository {
    suspend fun save(practice: CustomPractice): Result<Unit>
    suspend fun delete(createdAtMillis: Long): Result<Unit>
    fun getCustomPracticeListFlow(): Flow<List<CustomPractice>>
}
