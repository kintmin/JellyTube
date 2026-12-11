package com.kintmin.jellytube.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SequentialWriterTest {

    @Test
    fun `앞의 쓰기가 suspend 해도 뒤의 쓰기는 그 뒤에 끝난다`() = runTest {
        val done = mutableListOf<String>()
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val writer = SequentialWriter(scope)

        writer.enqueue { delay(100); done += "복원 행" }
        writer.enqueue { done += "마지막 센서 값" }
        advanceUntilIdle()
        scope.cancel()

        assertEquals(listOf("복원 행", "마지막 센서 값"), done)
    }
}
