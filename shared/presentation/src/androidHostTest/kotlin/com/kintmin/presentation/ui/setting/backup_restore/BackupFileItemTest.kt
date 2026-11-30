package com.kintmin.presentation.ui.setting.backup_restore

import com.kintmin.domain.backup.model.FolderBackup
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupFileItemTest {

    @Test
    fun `이름의 날짜로 부르고 날짜가 없는 옛 파일은 옛 버전이라고 부른다`() {
        assertEquals("2026년 12월 1일 백업", FolderBackup("JellyTube_20261201_a.json.gz", LocalDate(2026, 12, 1)).toItem().title)
        assertEquals("이전 버전의 백업", FolderBackup("jellytube-backup.json.gz", null).toItem().title)
    }
}
