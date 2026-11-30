package com.kintmin.presentation.port

import com.kintmin.domain.secret_mode.usecase.FetchSecretAudioMediaIdListFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackLogTest {

    private val debugLogs = mutableListOf<DebugLog>()
    private val errorLogs = mutableListOf<ErrorLog>()
    private val appLog: AppLog = mockk(relaxed = true) {
        every { sendDebugLog(any()) } answers { debugLogs += firstArg<DebugLog>() }
        every { sendErrorLog(any()) } answers { errorLogs += firstArg<ErrorLog>() }
    }

    @Test
    fun `곡 바뀜은 대상 id 와 이유를 싣는다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))

        log.songChanged(mediaId = "7", title = "노래 제목", reason = "다음 곡")

        assertEquals(LogTag.PLAYBACK, debugLogs.single().tag)
        assertEquals("곡 바뀜(다음 곡): mediaId=7 노래 제목", debugLogs.single().message)
    }

    @Test
    fun `비밀 곡의 제목은 가린다`() = runTest {
        val log = playbackLog(secretIds = flowOf(listOf(7)))

        log.songChanged(mediaId = "7", title = "비밀 노래", reason = "다음 곡")
        log.songChanged(mediaId = "8", title = "드러난 노래", reason = "다음 곡")

        assertEquals("곡 바뀜(다음 곡): mediaId=7 <비밀>", debugLogs[0].message)
        assertEquals("곡 바뀜(다음 곡): mediaId=8 드러난 노래", debugLogs[1].message)
    }

    @Test
    fun `비밀 곡 목록이 오기 전에는 가린다`() = runTest {
        val log = playbackLog(secretIds = emptyFlow())

        log.songChanged(mediaId = "7", title = "판정할 수 없는 노래", reason = "재생목록 시작")

        assertEquals("곡 바뀜(재생목록 시작): mediaId=7 <비밀>", debugLogs.single().message)
    }

    @Test
    fun `대상 id 를 읽을 수 없으면 가린다`() = runTest {
        val log = playbackLog(secretIds = flowOf(listOf(7)))

        log.songChanged(mediaId = null, title = "큐가 비면 오는 줄", reason = "재생목록 바뀜")

        assertEquals("곡 바뀜(재생목록 바뀜): mediaId=null <비밀>", debugLogs.single().message)
    }

    @Test
    fun `재생과 일시정지는 같은 형식으로 남는다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))

        log.playStateChanged(isPlaying = true, mediaId = "3", reason = "리모컨")
        log.playStateChanged(isPlaying = false, mediaId = "3", reason = "이어폰 빠짐")

        assertEquals("재생(리모컨): mediaId=3", debugLogs[0].message)
        assertEquals("일시정지(이어폰 빠짐): mediaId=3", debugLogs[1].message)
    }

    @Test
    fun `실패는 오류 로그로 가고 예외를 그대로 넘긴다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))
        val cause = IllegalStateException("디코더 없음")

        log.failed(message = "재생 실패", mediaId = "9", throwable = cause)

        assertEquals(LogTag.PLAYBACK, errorLogs.single().tag)
        assertEquals("재생 실패 mediaId=9", errorLogs.single().message)
        assertEquals(cause, errorLogs.single().throwable)
    }

    private fun TestScope.playbackLog(secretIds: Flow<List<Int>>): PlaybackLog {
        val fetchSecretAudioMediaIdListFlowUseCase: FetchSecretAudioMediaIdListFlowUseCase = mockk {
            every { this@mockk() } returns secretIds
        }
        return PlaybackLog(appLog, fetchSecretAudioMediaIdListFlowUseCase, this).also { runCurrent() }
    }
}
