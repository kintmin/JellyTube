package com.kintmin.data.engine.transliteration

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.lyrics.rule.hasHangul
import com.kintmin.domain.lyrics.rule.hasKana
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** 사전은 처음 쓸 때 매핑하고 계속 들고 있는다. 매핑이라 heap 을 차지하지 않는다. */
internal class LyricsTransliteratorImpl(
    private val openDictionary: suspend () -> MappedBytes,
) : LyricsTransliterator {

    private val mutex = Mutex()
    private var analyzer: JapaneseMorphemeAnalyzer? = null

    override suspend fun transliterate(text: String, toHangul: Boolean): Result<String> = suspendRunCatching {
        require(text.isNotBlank()) { "text is empty" }
        // 한국어 곡은 일본어 사전을 받지 않고 옮긴다.
        if (!toHangul && text.hasHangul()) return@suspendRunCatching HangulToRoman.convert(text)

        val convertKana = if (toHangul) KanaToHangul::convert else KanaToRoman::convert
        val analyzer = analyzer()
        withContext(Dispatchers.Default) {
            text.split('\n').joinToString("\n") { line -> transliterateLine(analyzer, line, convertKana) }
        }
    }

    private suspend fun analyzer(): JapaneseMorphemeAnalyzer = mutex.withLock {
        analyzer ?: withContext(Dispatchers.IO) { JapaneseMorphemeAnalyzer(openDictionary()) }.also { analyzer = it }
    }
}

/** 앞 말에 붙여 읽는 것을 한 덩어리로 묶고, 덩어리 사이를 띄운다. 일본어가 없는 줄은 그대로 둔다. */
private fun transliterateLine(analyzer: JapaneseMorphemeAnalyzer, line: String, convertKana: (String) -> String): String {
    if (!line.hasKana() && line.none { it in KANJI }) return line
    return line.split(WHITESPACE)
        .filter { it.isNotEmpty() }
        .flatMap { chunk ->
            analyzer.analyze(chunk).fold(mutableListOf<StringBuilder>()) { groups, morpheme ->
                val sound = morpheme.sound()
                if (morpheme.attachesToPrevious && groups.isNotEmpty()) groups.last().append(sound) else groups += StringBuilder(sound)
                groups
            }
        }
        .map { convertKana(it.toString()).trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}

/** 사전의 읽기는 표기대로라 조사 は·へ 가 ハ·ヘ 다. 부르는 소리(ワ·エ)로 바꾼다. */
private fun Morpheme.sound(): String = when (surface) {
    "へ" -> "エ"
    in TOPIC_PARTICLE_ENDINGS -> reading.dropLast(1) + "ワ"
    else -> reading
}

/** 조사 は 와, 그것으로 끝나는데 사전이 한 단어로 둔 말. */
private val TOPIC_PARTICLE_ENDINGS = setOf(
    "は", "こんにちは", "こんばんは", "では", "それでは", "ならでは", "からには", "ときには", "時には", "なかには", "さらには",
    "ついては", "ひいては", "さては", "はては", "果ては", "または", "又は", "もしくは", "若しくは", "あるいは", "或いは", "或は",
    "ないしは", "まずは", "ようは", "要は", "じつは", "実は", "じっさいは", "実際は", "ほうとうは", "本当は", "おそらくは", "恐らくは",
    "おしむらくは", "惜しむらくは", "ねがわくは", "願わくは", "こいねがわくは", "冀くは", "希くは", "庶幾は",
)

private val KANJI = '\u3400'..'\u9FFF'

// `\s` 는 전각 공백(U+3000)을 잡지 않는다.
private val WHITESPACE = Regex("[\\s\\u3000]+")
