package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportMigrationDataUseCaseTest {

    private val repository = mockk<DataMigrationRepository> {
        coEvery { exportData(any()) } returns Result.success(
            MigrationExport(
                snapshot = MigrationSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
                files = emptyList(),
                downloadSettings = null,
            ),
        )
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getShouldInsertAtTopOnDownloadFlow() } returns flowOf(true)
        every { getPlaylistIdOnDownloadFlow() } returns flowOf(14)
    }

    @Test
    fun `동기화에는 다운로드 설정 두 개를 함께 싣는다`() = runTest {
        val scope = MigrationScope.Everything(includesSecret = false)

        val export = ExportMigrationDataUseCase(repository, audioTrackRepository)(scope).getOrThrow()

        assertEquals(MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = 14), export.downloadSettings)
    }

    @Test
    fun `곡이나 플레이리스트만 공유할 때는 설정을 싣지 않는다`() = runTest {
        val scope = MigrationScope.AudioMedias(setOf(101))

        val export = ExportMigrationDataUseCase(repository, audioTrackRepository)(scope).getOrThrow()

        assertNull(export.downloadSettings)
    }
}
