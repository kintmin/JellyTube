package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EarTestPlayerTest {

    private val sound = nextRhythmQuestion(RhythmTest.DRUMS, EarTestLevel.BEGINNER, previous = null).sound
    private val playbackController = mockk<PlaybackController>(relaxed = true)

    @Test
    fun `들려주면 재생 중이던 곡을 멈춘다`() = runTest(UnconfinedTestDispatcher()) {
        every { playbackController.isPlaying } returns true
        val player = EarTestPlayer(backgroundScope, mockk(relaxed = true), playbackController) {}

        player.play(EarTestPart.WHOLE, sound)

        verify { playbackController.pause() }
    }

    @Test
    fun `소리가 다 나면 드럼의 여운을 재생하는 중이어도 울리지 않는 것으로 알린다`() = runTest(UnconfinedTestDispatcher()) {
        val lingering = mockk<MelodyPlayer>(relaxed = true) {
            every { isPlaying } returns true
            every { currentPositionMs } returns 60_000
        }
        var sounding: Sounding? = Sounding(EarTestPart.WHOLE, isLeadIn = false)

        EarTestPlayer(backgroundScope, lingering, playbackController) { sounding = it }.play(EarTestPart.WHOLE, sound)

        assertNull(sounding)
    }
}
