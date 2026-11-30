package com.kintmin.domain.audio_play_setting

import com.kintmin.domain.audio_play_setting.repository.AudioPlaySettingRepository
import com.kintmin.domain.audio_play_setting.usecase.UpdatePlaybackPitchSemitoneUseCase
import com.kintmin.domain.audio_play_setting.usecase.UpdatePlaybackSpeedUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UpdatePlaybackSettingLogTest {

    private val repository: AudioPlaySettingRepository = mockk()
    private val appLog: AppLog = mockk(relaxed = true)
    private val failure = IllegalStateException("저장 실패")

    @Test
    fun `속도를 바꾸면 디버그 로그를 남긴다`() = runTest {
        coEvery { repository.updatePlaybackSpeed(1.5f) } returns Result.success(Unit)

        UpdatePlaybackSpeedUseCase(repository, appLog)(1.5f)

        verify { appLog.sendDebugLog(match { it.tag == LogTag.PLAYBACK && it.message == "재생 속도 바꿈: speed=1.5" }) }
    }

    @Test
    fun `속도 저장이 실패하면 예외를 실어 오류 로그를 남긴다`() = runTest {
        coEvery { repository.updatePlaybackSpeed(1.5f) } returns Result.failure(failure)

        UpdatePlaybackSpeedUseCase(repository, appLog)(1.5f)

        verify { appLog.sendErrorLog(match { it.tag == LogTag.PLAYBACK && it.message == "재생 속도 바꾸기 실패: speed=1.5" && it.throwable === failure }) }
    }

    @Test
    fun `음정을 바꾸면 디버그 로그를 남긴다`() = runTest {
        coEvery { repository.updatePlaybackPitchSemitone(2) } returns Result.success(Unit)

        UpdatePlaybackPitchSemitoneUseCase(repository, appLog)(2)

        verify { appLog.sendDebugLog(match { it.tag == LogTag.PLAYBACK && it.message == "음정 바꿈: semitone=2" }) }
    }

    @Test
    fun `음정 저장이 실패하면 예외를 실어 오류 로그를 남긴다`() = runTest {
        coEvery { repository.updatePlaybackPitchSemitone(2) } returns Result.failure(failure)

        UpdatePlaybackPitchSemitoneUseCase(repository, appLog)(2)

        verify { appLog.sendErrorLog(match { it.tag == LogTag.PLAYBACK && it.message == "음정 바꾸기 실패: semitone=2" && it.throwable === failure }) }
    }
}
