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
            val morphemes = analyzer.analyze(chunk)
            morphemes.foldIndexed(mutableListOf<StringBuilder>()) { index, groups, morpheme ->
                val sound = morphemes.soundAt(index)
                if (morpheme.attachesToPrevious && groups.isNotEmpty()) groups.last().append(sound) else groups += StringBuilder(sound)
                groups
            }
        }
        .map { convertKana(it.toString()).trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}

/** 사전의 읽기는 표기대로라 조사 は·へ 가 ハ·ヘ 다. 부르는 소리(ワ·エ)로 바꾼다. */
private fun List<Morpheme>.soundAt(index: Int): String {
    val morpheme = this[index]
    return when (morpheme.surface) {
        "は" -> if (isParticleAt(index)) "ワ" else morpheme.reading
        "へ" -> if (isParticleAt(index)) "エ" else morpheme.reading
        in TOPIC_PARTICLE_ENDINGS -> morpheme.reading.dropLast(1) + "ワ"
        else -> morpheme.reading
    }
}

/** 사전은 はなればなれ·あはは 의 は 도 조사처럼 한 글자로 끊는다. 조사는 말 뒤에 하나만 온다. */
private fun List<Morpheme>.isParticleAt(index: Int): Boolean {
    val surface = this[index].surface
    if (startsPhraseAt(index) || this[index - 1].surface == surface) return false
    val isLaughter = getOrNull(index + 1)?.surface == surface &&
        startsPhraseAt(index - 1) && this[index - 1].surface.let { it.length == 1 && it.hasKana() }
    return !isLaughter
}

private fun List<Morpheme>.startsPhraseAt(index: Int): Boolean =
    index == 0 || this[index - 1].surface.last() in PHRASE_OPENERS

/** 조사 は 로 끝나는데 사전이 한 단어로 둔 말. */
private val TOPIC_PARTICLE_ENDINGS = setOf(
    "こんにちは", "こんばんは", "では", "それでは", "ならでは", "からには", "ときには", "時には", "なかには", "さらには",
    "ついては", "ひいては", "さては", "はては", "果ては", "または", "又は", "もしくは", "若しくは", "あるいは", "或いは", "或は",
    "ないしは", "まずは", "ようは", "要は", "じつは", "実は", "じっさいは", "実際は", "ほうとうは", "本当は", "おそらくは", "恐らくは",
    "おしむらくは", "惜しむらくは", "ねがわくは", "願わくは", "こいねがわくは", "冀くは", "希くは", "庶幾は",
)

private const val PHRASE_OPENERS = "「『（(、。，．,.！？!?…〜~"

private val KANJI = '\u3400'..'\u9FFF'

// `\s` 는 전각 공백(U+3000)을 잡지 않는다.
private val WHITESPACE = Regex("[\\s\\u3000]+")
