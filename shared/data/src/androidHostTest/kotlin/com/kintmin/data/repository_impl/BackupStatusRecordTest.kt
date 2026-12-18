package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtilImpl
import com.kintmin.data.local_datastore.InMemoryDataStore
import com.kintmin.domain.backup.model.BackupFolder
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupStatusRecordTest {

    private val repository = BackupRepositoryImpl(
        datastoreUtil = DatastoreUtilImpl(InMemoryDataStore()),
        fileManager = mockk(),
        backupFolderAccess = mockk(),
    )

    @Test
    fun `폴더를 바꾸면 옛 폴더에 쓴 백업의 용량은 지우고 성공 시각은 남긴다`() = runTest {
        repository.registerFolder(BackupFolder("A", "A")).getOrThrow()
        repository.recordSuccess(atMillis = 1_000L, bytes = 48_000L).getOrThrow()

        repository.registerFolder(BackupFolder("B", "B")).getOrThrow()

        val status = repository.getStatusFlow().first()
        assertEquals(BackupFolder("B", "B"), status.folder)
        assertNull(status.lastSuccessBytes)
        // 복원이 이것으로 이 설치가 백업한 적이 있는지 가린다. 지우면 남의 설치 값을 이어받는다.
        assertEquals(1_000L, status.lastSuccessMillis)
    }
}
