package com.kintmin.data.remote.client.migration

import com.kintmin.fileshare.FileShareConstants
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationFormatCompatibilityTest {

    @Test
    fun `규약 번호가 다른 기기는 찾을 때 고를 수 없다`() {
        assertFalse(isCompatibleMigrationFormat((FileShareConstants.MIGRATION_FORMAT_VERSION + 1).toString()))
    }

    @Test
    fun `규약 번호가 같거나 읽지 못했으면 고를 수 있다`() {
        assertTrue(isCompatibleMigrationFormat(FileShareConstants.MIGRATION_FORMAT_VERSION.toString()))
        assertTrue(isCompatibleMigrationFormat(null))
    }
}
