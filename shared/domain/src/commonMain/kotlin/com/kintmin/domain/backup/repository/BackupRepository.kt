package com.kintmin.domain.backup.repository

import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.model.FolderBackup
import kotlinx.coroutines.flow.Flow

interface BackupRepository {

    fun getStatusFlow(): Flow<BackupStatus>

    suspend fun registerFolder(folder: BackupFolder): Result<Unit>

    suspend fun write(content: BackupContent): Result<Long>

    suspend fun listFolderBackups(): Result<List<FolderBackup>>

    suspend fun readFolderBackup(fileName: String): Result<BackupContent?>

    suspend fun getInstallId(): Result<String>

    suspend fun adoptInstallId(installId: String): Result<Unit>

    suspend fun recordSuccess(atMillis: Long, bytes: Long): Result<Unit>

    suspend fun recordFailure(atMillis: Long, reason: BackupFailureReason): Result<Unit>

    fun getHasShownBackupNoticeFlow(): Flow<Boolean>
    suspend fun markBackupNoticeShown(): Result<Unit>
    suspend fun resetBackupNoticeShown(): Result<Unit>
}
