package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.domain.listening_mode.model.ListeningModeCamera
import com.kintmin.domain.listening_mode.model.ListeningModeCover
import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModePin
import com.kintmin.domain.listening_mode.model.ListeningModePlaybackBarStyle
import com.kintmin.domain.listening_mode.model.ListeningModeScreenEffect
import com.kintmin.domain.listening_mode.model.ListeningModeText
import com.kintmin.domain.listening_mode.model.ListeningModeWeather
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningModeLayoutTest {

    private fun repository(stored: String?) = ListeningModeRepositoryImpl(
        dataStore = mockk(),
        datastoreUtil = mockk<DatastoreUtil> {
            every { getData(PreferencesKey.ListeningModeLayout) } returns flowOf(stored)
        },
    )

    private suspend fun saved(layout: ListeningModeLayout): String {
        val saved = slot<String>()
        val datastoreUtil = mockk<DatastoreUtil> {
            coEvery { updateData(PreferencesKey.ListeningModeLayout, capture(saved)) } returns Result.success(Unit)
        }
        ListeningModeRepositoryImpl(dataStore = mockk(), datastoreUtil = datastoreUtil).updateListeningModeLayout(layout)
        return saved.captured
    }

    @Test
    fun `읽을 수 없는 값이면 기본 배치로 떨어진다`() = runTest {
        assertEquals(ListeningModeLayout.DEFAULT, repository(stored = "{broken").getListeningModeLayoutFlow().first())
    }

    @Test
    fun `저장한 배치를 그대로 되읽는다`() = runTest {
        val layout = ListeningModeLayout(
            cover = ListeningModeCover(zoom = 1.5f, centerX = 0.4f, centerY = 0.6f),
            lyrics = ListeningModePanel(x = 0.1f, y = 0.2f, width = 0.5f),
            lyricsLineCount = 5,
            playbackBar = ListeningModePanel(x = 0.3f, y = 0.7f, width = 0.6f),
            playbackTime = ListeningModePanel(x = 0.2f, y = 0.6f, width = 0.25f),
            playbackBarStyle = ListeningModePlaybackBarStyle.TEXT,
            clock = ListeningModePanel(x = 0.6f, y = 0.1f, width = 0.3f),
            texts = listOf(
                ListeningModeText(id = 1, content = "비 오는 밤", panel = ListeningModePanel(0.2f, 0.3f, 0.25f)),
                ListeningModeText(id = 4, content = "공부 중", panel = ListeningModePanel(0.5f, 0.6f, 0.15f)),
            ),
            shown = setOf(ListeningModePin.LYRICS, ListeningModePin.CLOCK),
            effects = ListeningModeEffects(
                weather = ListeningModeWeather.SNOW,
                screen = ListeningModeScreenEffect.GLITCH,
                camera = ListeningModeCamera.SWAY,
            ),
        )

        assertEquals(layout, repository(stored = saved(layout)).getListeningModeLayoutFlow().first())
    }

    @Test
    fun `모르는 필드가 있어도 읽는다`() = runTest {
        val stored = saved(ListeningModeLayout.DEFAULT.copy(lyricsLineCount = 5)).dropLast(1) + ""","future":"field"}"""

        assertEquals(5, repository(stored).getListeningModeLayoutFlow().first().lyricsLineCount)
    }

    @Test
    fun `모르는 이펙트 이름이면 기본 배치로 떨어진다`() = runTest {
        val rain = ListeningModeLayout.DEFAULT.copy(
            lyricsLineCount = 5,
            effects = ListeningModeLayout.DEFAULT.effects.copy(weather = ListeningModeWeather.RAIN),
        )
        val stored = saved(rain).replace("\"RAIN\"", "\"STORM\"")

        assertEquals(ListeningModeLayout.DEFAULT, repository(stored).getListeningModeLayoutFlow().first())
    }
}
