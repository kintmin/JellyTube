package com.kintmin.data.transliteration

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.toByteString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadDictionaryTest {

    private val body = "dictionary".encodeToByteArray()
    private val sha256 = body.toByteString().sha256().hex()

    @Test
    fun matchingHash_returnsBody() = runTest {
        val bytes = downloadDictionary(client { respond(body) }, URL, sha256)

        assertArrayEquals(body, bytes)
    }

    @Test
    fun differentHash_fails() = runTest {
        val result = runCatching { downloadDictionary(client { respond("tampered") }, URL, sha256) }

        assertTrue(result.isFailure)
    }

    @Test
    fun missingFile_fails() = runTest {
        val result = runCatching { downloadDictionary(client { respondError(HttpStatusCode.NotFound) }, URL, sha256) }

        assertTrue(result.isFailure)
    }

    private fun client(handler: MockRequestHandler): HttpClient =
        HttpClient(MockEngine(handler)) { install(HttpTimeout) }

    private companion object {
        const val URL = "https://example.com/ipadic.bin.gzip"
    }
}
