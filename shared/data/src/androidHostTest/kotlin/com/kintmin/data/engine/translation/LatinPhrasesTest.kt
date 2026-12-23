package com.kintmin.data.engine.translation

import org.junit.Assert.assertEquals
import org.junit.Test

class LatinPhrasesTest {

    private val requested = mutableListOf<String>()
    private val fakeEngine: (List<String>) -> List<String> = { requests ->
        requested += requests
        requests.map { "번역됨" }
    }

    @Test
    fun 알파벳_조각이_섞인_줄은_나머지_조각만_넘기고_알파벳_조각은_제자리에_둔다() {
        val result = translateKeepingLatinPhrases(
            listOf("저 멀리서도, oh (oh), my (my) gosh (gosh)", "너의 이름을 부르고 있었어", "Baby, got me looking so crazy"),
            "ko",
            fakeEngine,
        )

        assertEquals(listOf("저 멀리서도", "너의 이름을 부르고 있었어", "Baby, got me looking so crazy"), requested)
        assertEquals(listOf("번역됨, oh (oh), my (my) gosh (gosh)", "번역됨", "번역됨"), result)
    }

    @Test
    fun 괄호_안의_알파벳_조각도_괄호와_함께_제자리에_둔다() {
        val result = translateKeepingLatinPhrases(listOf("No push and pull, 너에게 갈게 (in a rush, in a rush)"), "ko", fakeEngine)

        assertEquals(listOf("너에게 갈게"), requested)
        assertEquals(listOf("No push and pull, 번역됨 (in a rush, in a rush)"), result)
    }

    @Test
    fun 알파벳을_쓰는_언어의_곡은_나누지_않는다() {
        val result = translateKeepingLatinPhrases(listOf("I miss you, 보고 싶어"), "en", fakeEngine)

        assertEquals(listOf("I miss you, 보고 싶어"), requested)
        assertEquals(listOf("번역됨"), result)
    }
}
