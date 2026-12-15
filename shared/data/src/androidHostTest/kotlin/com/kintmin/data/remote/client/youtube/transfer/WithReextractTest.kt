package com.kintmin.data.remote.client.youtube.transfer

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class WithReextractTest {

    @Test
    fun `주소가 상한 거부는 HLS 를 먼저 골라 한 번만 다시 추출한다`() = runTest {
        val attempts = mutableListOf<Boolean>()

        val error = runCatching {
            withReextract { preferHls ->
                attempts += preferHls
                throw TransferRejectedException(403)
            }
        }.exceptionOrNull()

        assertEquals(listOf(false, true), attempts)
        assertEquals(403, (error as TransferRejectedException).statusCode)
    }

    @Test
    fun `봇 차단 같은 거부는 다시 추출하지 않는다`() = runTest {
        val attempts = mutableListOf<Boolean>()

        runCatching {
            withReextract { preferHls ->
                attempts += preferHls
                throw TransferRejectedException(429)
            }
        }

        assertEquals(listOf(false), attempts)
    }
}
