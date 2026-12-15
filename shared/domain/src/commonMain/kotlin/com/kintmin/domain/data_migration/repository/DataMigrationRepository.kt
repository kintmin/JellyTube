package com.kintmin.domain.data_migration.repository

import com.kintmin.domain.data_migration.model.MigrationApplyResult
import com.kintmin.domain.data_migration.model.MigrationEndpoint
import com.kintmin.domain.data_migration.model.MigrationExport
import com.kintmin.domain.data_migration.model.MigrationFile
import com.kintmin.domain.data_migration.model.MigrationFileEntry
import com.kintmin.domain.data_migration.model.MigrationPlan
import com.kintmin.domain.data_migration.model.MigrationScope
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationStagingArea
import com.kintmin.domain.data_migration.model.MigrationSummary

interface DataMigrationRepository {

    suspend fun exportData(scope: MigrationScope): Result<MigrationExport>

    suspend fun resolveFilePath(file: MigrationFile): Result<String>

    suspend fun fetchSnapshot(): Result<MigrationSnapshot>

    fun isPlayableAudioFile(fileName: String): Boolean

    suspend fun pair(endpoint: MigrationEndpoint, code: String): Result<String>

    suspend fun fetchRemoteExport(endpoint: MigrationEndpoint, token: String): Result<MigrationExport>

    suspend fun stageFile(
        area: MigrationStagingArea,
        endpoint: MigrationEndpoint,
        token: String,
        entry: MigrationFileEntry,
        onReceived: (Long) -> Unit,
    ): Result<Unit>

    suspend fun applyPlan(area: MigrationStagingArea, plan: MigrationPlan): Result<MigrationApplyResult>

    suspend fun stageLocalFile(area: MigrationStagingArea, fileFullPath: String, file: MigrationFile): Result<Unit>

    suspend fun stageText(area: MigrationStagingArea, file: MigrationFile, text: String): Result<Unit>

    suspend fun fetchStagedFiles(area: MigrationStagingArea): Result<Set<MigrationFile>>

    suspend fun clearStaging(area: MigrationStagingArea): Result<Unit>

    suspend fun clearStaleStaging(area: MigrationStagingArea, idleSinceMillis: Long): Result<Unit>

    suspend fun notifyFinished(endpoint: MigrationEndpoint, token: String, summary: MigrationSummary): Result<Unit>

    suspend fun notifyDeclined(endpoint: MigrationEndpoint, token: String): Result<Unit>
}
