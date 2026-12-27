package com.kintmin.data.engine.translation

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTranslatorTest {

    private class FakeEngine(
        private val languages: Map<String, String?>,
        private val translate: (List<String>, String) -> List<String> = { lines, language ->
            lines.map { "$language:$it" }
        },
    ) : LyricsTranslationEngine {
        val translateRequests = mutableListOf<Pair<List<String>, String>>()

        override val isSupported = true

        override suspend fun supportsTarget(language: String) = language in setOf("ko", "en", "ja", "pt", "nb", "zh-Hans", "zh-Hant")

        override suspend fun detectLanguages(texts: List<String>): List<String?> {
            return texts.map { languages[it] }
        }

        override suspend fun translate(lines: List<String>, source: String, target: String): List<String> {
            translateRequests += lines to source
            return translate(lines, source)
        }
    }

    private fun translator(engine: LyricsTranslationEngine, systemLanguage: String = "ko-KR") =
        LyricsTranslator(engine) { systemLanguage }

    @Test
    fun `시스템 언어를 엔진의 언어로 맞추고 번역하지 못하는 언어면 영어로 한다`() = runTest {
        val expected = mapOf(
            "ko-KR" to "ko",
            "pt-BR" to "pt",
            "no-NO" to "nb",
            "zh-CN" to "zh-Hans",
            "zh-TW" to "zh-Hant",
            "zh-Hant-HK" to "zh-Hant",
            "zh-Hans-HK" to "zh-Hans",
            "xx-XX" to "en",
        )

        assertEquals(expected, expected.mapValues { (tag, _) -> translator(FakeEngine(emptyMap()), tag).userLanguage() })
    }

    @Test
    fun `사용자 언어로 된 줄은 원문 그대로 두고 나머지를 그 언어로 번역한다`() = runTest {
        val engine = FakeEngine(mapOf("사랑해" to "ko", "love" to "en"))

        assertEquals("ko:사랑해\nlove", translator(engine, "en-US").translate("사랑해\nlove", null).getOrThrow())
    }

    @Test
    fun `출발 언어를 알면 줄마다 감지하지 않고 모든 줄을 그 언어로 번역한다`() = runTest {
        val engine = FakeEngine(mapOf("Hype boy, 너만 원해" to "tr", "눈을 감아, ah-ah" to "id", "baby" to "en"))

        val result = translator(engine, "en-US").translate("Hype boy, 너만 원해\n눈을 감아, ah-ah\nbaby", "ko")

        assertEquals(listOf(listOf("Hype boy, 너만 원해", "눈을 감아, ah-ah", "baby") to "ko"), engine.translateRequests)
        assertEquals("ko:Hype boy, 너만 원해\nko:눈을 감아, ah-ah\nko:baby", result.getOrThrow())
    }

    @Test
    fun `줄마다 감지한 언어로 묶어 번역하고 제자리에 둔다`() = runTest {
        val engine = FakeEngine(mapOf("hello" to "en", "君の名は" to "ja", "bye" to "en"))

        val result = translator(engine).translate("hello\n君の名は\nbye", null)

        assertEquals(listOf(listOf("hello", "bye") to "en", listOf("君の名は") to "ja"), engine.translateRequests)
        assertEquals("en:hello\nja:君の名は\nen:bye", result.getOrThrow())
    }

    @Test
    fun `한국어 줄과 언어를 모르는 줄은 원문 그대로 둔다`() = runTest {
        val engine = FakeEngine(mapOf("사랑해" to "ko", "la la" to null, "love" to "en"))

        val result = translator(engine).translate("사랑해\nla la\nlove", null)

        assertEquals(listOf(listOf("love") to "en"), engine.translateRequests)
        assertEquals("사랑해\nla la\nen:love", result.getOrThrow())
    }

    @Test
    fun `빈 줄은 제자리에 둔다`() = runTest {
        val engine = FakeEngine(mapOf("a" to "en", "b" to "en"))

        val result = translator(engine).translate("a\n\nb\n  ", null)

        assertEquals("en:a\n\nen:b\n  ", result.getOrThrow())
    }

    @Test
    fun `한 언어의 번역이 실패하면 그 줄만 원문으로 두고 나머지는 번역한다`() = runTest {
        val engine = FakeEngine(mapOf("love" to "en", "oh oh" to "de")) { lines, language ->
            if (language == "de") error("모델 다운로드 실패")
            lines.map { "$language:$it" }
        }

        val result = translator(engine).translate("love\noh oh", null)

        assertEquals("en:love\noh oh", result.getOrThrow())
    }

    @Test
    fun `모든 언어의 번역이 실패하면 실패한다`() = runTest {
        val engine = FakeEngine(mapOf("love" to "en", "oh oh" to "de")) { _, _ -> error("앱이 백그라운드에 있음") }

        val result = translator(engine).translate("love\noh oh", null)

        assertTrue(result.isFailure)
    }

    @Test
    fun `번역 결과 줄 수가 다르면 실패한다`() = runTest {
        val engine = FakeEngine(mapOf("a" to "en", "b" to "en")) { lines, _ -> lines.drop(1) }

        val result = translator(engine).translate("a\nb", null)

        assertTrue(result.isFailure)
    }
}
