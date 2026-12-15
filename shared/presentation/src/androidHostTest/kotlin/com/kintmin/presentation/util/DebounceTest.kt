package com.kintmin.presentation.util

import com.kintmin.presentation.util.Debounce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class DebounceTest {

    @Test
    fun `Debounce 기본동작 테스트`() = runTest {
        val expectedCallCount = 5
        val debounceRepeatCount = 5
        val debounce = Debounce(500L)
        var callCount = 0

        coroutineScope {
            repeat(expectedCallCount) {
                coroutineScope {
                    repeat(debounceRepeatCount) {
                        launch { debounce { ++callCount } }
                    }
                    delay(10.milliseconds)
                    assertEquals(it, callCount)
                    delay(600.milliseconds)
                    assertEquals(it + 1, callCount)
                }
            }
        }

        assertEquals(expectedCallCount, callCount)
    }

    @Test
    fun `Debounce의 action 에러는 부모 스코프로 전파되어야 한다`() = runTest {
        val errorMessage = "테스트"
        val debounce = Debounce(500L)

        val result = runCatching {
            coroutineScope {
                debounce {
                    throw Exception(errorMessage)
                }
            }
        }

        assertEquals(errorMessage, result.exceptionOrNull()!!.message)
    }

    @Test
    fun `Debounce는 부모 context의 취소 전파를 받아야 한다`() = runTest {
        val debounce = Debounce(500L)
        var called = false
        val parentJob = launch { debounce { called = true } }

        delay(100.milliseconds)
        parentJob.cancel()

        delay(1.seconds)
        assertEquals(false, called)
    }
}