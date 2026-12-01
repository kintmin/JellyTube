package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.domain.app_setting.model.PlaylistViewMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSettingPlaylistViewModeTest {

    private fun repository(stored: String?) = AppSettingRepositoryImpl(
        datastoreUtil = mockk<DatastoreUtil> {
            every { getData(PreferencesKey.PlaylistViewMode) } returns flowOf(stored)
        },
    )

    @Test
    fun `고른 적이 없으면 격자다`() = runTest {
        assertEquals(PlaylistViewMode.GRID, repository(stored = null).getPlaylistViewModeFlow().first())
    }

    @Test
    fun `저장된 이름을 그대로 읽는다`() = runTest {
        assertEquals(PlaylistViewMode.LIST, repository(stored = "LIST").getPlaylistViewModeFlow().first())
    }

    @Test
    fun `모르는 이름이면 격자로 떨어진다`() = runTest {
        assertEquals(PlaylistViewMode.GRID, repository(stored = "HUGE_GRID").getPlaylistViewModeFlow().first())
    }

    @Test
    fun `이름으로 저장한다`() = runTest {
        val datastoreUtil = mockk<DatastoreUtil> {
            coEvery { updateData(PreferencesKey.PlaylistViewMode, any()) } returns Result.success(Unit)
        }

        AppSettingRepositoryImpl(datastoreUtil).updatePlaylistViewMode(PlaylistViewMode.COMPACT_GRID)

        coVerify { datastoreUtil.updateData(PreferencesKey.PlaylistViewMode, "COMPACT_GRID") }
    }
}
