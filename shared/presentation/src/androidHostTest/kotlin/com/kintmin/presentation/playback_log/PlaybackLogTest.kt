package com.kintmin.presentation.playback_log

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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
    fun `비밀 곡의 제목은 가린다`() = runTest {
        val log = playbackLog(secretIds = flowOf(listOf(7)))

        log.songChanged(mediaId = "7", title = "비밀 노래", reason = "다음 곡")
        log.songChanged(mediaId = "8", title = "드러난 노래", reason = "다음 곡")

        assertTrue(debugLogs[0].message.contains("mediaId=7"))
        assertFalse(debugLogs[0].message.contains("비밀 노래"))
        assertTrue(debugLogs[1].message.contains("드러난 노래"))
    }

    @Test
    fun `비밀 곡 목록이 오기 전에는 가린다`() = runTest {
        val log = playbackLog(secretIds = emptyFlow())

        log.songChanged(mediaId = "7", title = "판정할 수 없는 노래", reason = "재생목록 시작")

        assertTrue(debugLogs.single().message.contains("mediaId=7"))
        assertFalse(debugLogs.single().message.contains("판정할 수 없는 노래"))
    }

    @Test
    fun `대상 id 를 읽을 수 없으면 가린다`() = runTest {
        val log = playbackLog(secretIds = flowOf(listOf(7)))

        log.songChanged(mediaId = null, title = "큐가 비면 오는 줄", reason = "재생목록 바뀜")

        assertFalse(debugLogs.single().message.contains("큐가 비면 오는 줄"))
    }

    @Test
    fun `건마다 다른 값은 메시지가 아니라 extras 로 보낸다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))

        log.failed(message = "곡 파일을 열 수 없음", mediaId = "9", detail = "file 9.m4a")
        log.failed(message = "곡 파일을 열 수 없음", mediaId = "10", detail = "file 10.m4a")

        assertEquals(setOf("곡 파일을 열 수 없음"), errorLogs.map { it.message }.toSet())
        assertEquals(mapOf("mediaId" to "9", "detail" to "file 9.m4a"), errorLogs[0].extras)
        assertEquals(mapOf("mediaId" to "10", "detail" to "file 10.m4a"), errorLogs[1].extras)
    }

    @Test
    fun `곡 바뀜과 재생 상태 바뀜은 재생 로그로 가고 대상 id 와 이유를 싣는다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))

        log.songChanged(mediaId = "7", title = "노래 제목", reason = "다음 곡")
        log.playStateChanged(isPlaying = true, mediaId = "3", reason = "리모컨")
        log.playStateChanged(isPlaying = false, mediaId = "3", reason = "리모컨")

        assertTrue(debugLogs.all { it.tag == LogTag.PLAYBACK })
        assertTrue(debugLogs[0].message.contains("mediaId=7") && debugLogs[0].message.contains("다음 곡"))
        assertTrue(debugLogs.drop(1).all { it.message.contains("mediaId=3") && it.message.contains("리모컨") })
        assertNotEquals(debugLogs[1].message, debugLogs[2].message)
    }

    @Test
    fun `실패는 오류 로그로 가고 예외를 그대로 넘긴다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))
        val cause = IllegalStateException("디코더 없음")

        log.failed(message = "재생 실패", mediaId = "9", throwable = cause)

        assertTrue(debugLogs.isEmpty())
        assertEquals(LogTag.PLAYBACK, errorLogs.single().tag)
        assertEquals("재생 실패", errorLogs.single().message)
        assertEquals(cause, errorLogs.single().throwable)
    }

    @Test
    fun `없는 값은 extras 에 싣지 않는다`() = runTest {
        val log = playbackLog(secretIds = flowOf(emptyList()))

        log.failed(message = "실패", mediaId = null)

        assertEquals(emptyMap<String, String>(), errorLogs.single().extras)
    }

    private fun TestScope.playbackLog(secretIds: Flow<List<Int>>): PlaybackLog {
        val fetchSecretAudioMediaIdListFlowUseCase: FetchSecretAudioMediaIdListFlowUseCase = mockk {
            every { this@mockk() } returns secretIds
        }
        return PlaybackLog(appLog, fetchSecretAudioMediaIdListFlowUseCase, this).also { runCurrent() }
    }
}
