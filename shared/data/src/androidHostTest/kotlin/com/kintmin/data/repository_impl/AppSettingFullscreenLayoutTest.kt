package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.domain.app_setting.model.FullscreenCover
import com.kintmin.domain.app_setting.model.FullscreenLayout
import com.kintmin.domain.app_setting.model.FullscreenPanel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSettingFullscreenLayoutTest {

    private fun repository(stored: String?) = AppSettingRepositoryImpl(
        datastoreUtil = mockk<DatastoreUtil> {
            every { getData(PreferencesKey.FullscreenLayout) } returns flowOf(stored)
        },
    )

    @Test
    fun `저장한 적이 없으면 기본 배치다`() = runTest {
        assertEquals(FullscreenLayout.DEFAULT, repository(stored = null).getFullscreenLayoutFlow().first())
    }

    @Test
    fun `읽을 수 없는 값이면 기본 배치로 떨어진다`() = runTest {
        assertEquals(FullscreenLayout.DEFAULT, repository(stored = "{broken").getFullscreenLayoutFlow().first())
    }

    @Test
    fun `저장한 배치를 그대로 되읽는다`() = runTest {
        val layout = FullscreenLayout(
            cover = FullscreenCover(zoom = 1.5f, centerX = 0.4f, centerY = 0.6f),
            lyrics = FullscreenPanel(x = 0.1f, y = 0.2f, width = 0.5f),
            lyricsLineCount = 5,
            playbackBar = FullscreenPanel(x = 0.3f, y = 0.7f, width = 0.6f),
            pinsLyrics = true,
            pinsPlaybackBar = false,
            pinsDisc = true,
        )
        val saved = slot<String>()
        val datastoreUtil = mockk<DatastoreUtil> {
            coEvery { updateData(PreferencesKey.FullscreenLayout, capture(saved)) } returns Result.success(Unit)
        }

        AppSettingRepositoryImpl(datastoreUtil).updateFullscreenLayout(layout)

        assertEquals(layout, repository(stored = saved.captured).getFullscreenLayoutFlow().first())
    }

    @Test
    fun `모르는 필드가 있어도 읽는다`() = runTest {
        val stored = """{"cover":{"zoom":1,"centerX":0.5,"centerY":0.5},"lyrics":{"x":0,"y":0,"width":0.4},""" +
            """"lyricsLineCount":3,"playbackBar":{"x":0,"y":0.8,"width":0.4},"effect":"snow"}"""

        assertEquals(3, repository(stored).getFullscreenLayoutFlow().first().lyricsLineCount)
    }
}
