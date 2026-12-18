package com.kintmin.presentation.app_scope

import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkResultToastsTest {

    @Test
    fun `앱을 보고 있지 않을 때 들어온 결과는 돌아와도 띄우지 않는다`() = runTest {
        val toasts = WorkResultToasts()
        val shown = mutableListOf<WorkResultNotice>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { toasts.notices.toList(shown) }

        toasts.show(WorkResultNotice.AudioEditSave.Failure)
        toasts.onAppVisibilityChanged(true)

        assertEquals(emptyList<WorkResultNotice>(), shown)
    }

    @Test
    fun `앱을 보고 있을 때 들어온 결과는 띄운다`() = runTest {
        val toasts = WorkResultToasts()
        val shown = mutableListOf<WorkResultNotice>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { toasts.notices.toList(shown) }
        toasts.onAppVisibilityChanged(true)

        toasts.show(WorkResultNotice.AudioEditSave.Failure)

        assertEquals(listOf(WorkResultNotice.AudioEditSave.Failure), shown)
    }

    @Test
    fun `앱을 내린 뒤에 들어온 결과는 버린다`() = runTest {
        val toasts = WorkResultToasts()
        val shown = mutableListOf<WorkResultNotice>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { toasts.notices.toList(shown) }
        toasts.onAppVisibilityChanged(true)
        toasts.onAppVisibilityChanged(false)

        toasts.show(WorkResultNotice.AudioEditSave.Failure)

        assertEquals(emptyList<WorkResultNotice>(), shown)
    }
}
