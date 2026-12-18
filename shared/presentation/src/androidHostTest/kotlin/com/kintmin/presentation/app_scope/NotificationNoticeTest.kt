package com.kintmin.presentation.app_scope

import com.kintmin.domain.audio_media.usecase.MarkNotificationNoticeShownUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationNoticeTest {

    private val markShown = mockk<MarkNotificationNoticeShownUseCase>(relaxed = true)

    private fun notice(isShown: Boolean = false) = NotificationNotice(
        fetchNotificationNoticeShownFlowUseCase = mockk { every { this@mockk() } returns flowOf(isShown) },
        markNotificationNoticeShownUseCase = markShown,
        scope = TestScope(UnconfinedTestDispatcher()),
    )

    @Test
    fun `아직 묻지 않았고 알림이 꺼져 있으면 먼저 설명한다`() {
        val notice = notice()

        notice.ask(isGranted = false)

        assertTrue(notice.isVisible.value)
    }

    @Test
    fun `이미 허용돼 있으면 묻지 않고 물어본 것으로 적는다`() {
        val notice = notice()

        notice.ask(isGranted = true)

        // 나중에 사용자가 알림을 꺼도 다시 묻지 않는다. 끈 것은 사용자의 선택이다.
        assertFalse(notice.isVisible.value)
        coVerify { markShown() }
    }

    @Test
    fun `한 번 물었으면 권한이 없어도 다시 묻지 않는다`() {
        val notice = notice(isShown = true)

        notice.ask(isGranted = false)

        assertFalse(notice.isVisible.value)
    }

    @Test
    fun `닫으면 다시 묻지 않도록 적는다`() {
        val notice = notice()
        notice.ask(isGranted = false)

        notice.close()

        assertFalse(notice.isVisible.value)
        coVerify { markShown() }
    }
}
