package com.kintmin.data.local_datastore

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DatastoreUtilImplTest {

    private val dataStore = InMemoryDataStore()
    private val util = DatastoreUtilImpl(dataStore)

    @Test
    fun `여러 항목을 한 번의 쓰기로 남긴다`() = runTest {
        util.updateData(
            PreferencesEntry(PreferencesKey.BackupLastSuccessMillis, 10L),
            PreferencesEntry(PreferencesKey.BackupLastSuccessBytes, 20L),
        ).getOrThrow()

        // 쓰기가 나뉘면 그 사이에 한쪽만 바뀐 값이 읽히거나, 뒤쪽 쓰기가 실패해 짝이 어긋난 채 남는다.
        assertEquals(1, dataStore.writeCount)
        assertEquals(10L, util.getData(PreferencesKey.BackupLastSuccessMillis).first())
        assertEquals(20L, util.getData(PreferencesKey.BackupLastSuccessBytes).first())
    }

    @Test
    fun `null 인 항목은 지운다`() = runTest {
        util.updateData(PreferencesKey.BackupLastSuccessBytes, 20L).getOrThrow()

        util.updateData(PreferencesEntry(PreferencesKey.BackupLastSuccessBytes, null)).getOrThrow()

        assertNull(util.getData(PreferencesKey.BackupLastSuccessBytes).first())
    }
}
