package com.kintmin.domain.app_log.repository

interface AppLogRepository {
    fun appendAppLog(type: String, message: String, tag: String? = null)
    suspend fun fetchAppLogDateList(): Result<List<String>>
    suspend fun fetchAppLogLineList(date: String): Result<List<String>>

    suspend fun fetchAppLogFileFullPaths(): Result<List<String>>
}
