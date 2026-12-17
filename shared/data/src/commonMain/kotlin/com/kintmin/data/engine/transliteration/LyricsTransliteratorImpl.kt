package com.kintmin.data.engine.transliteration

import com.kintmin.domain.common.suspendRunCatching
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

    override suspend fun transliterateToKorean(text: String): Result<String> = suspendRunCatching {
        require(text.isNotBlank()) { "text is empty" }
        val analyzer = analyzer()
        withContext(Dispatchers.Default) {
            text.split('\n').joinToString("\n") { line -> transliterateLine(analyzer, line) }
        }
    }

    private suspend fun analyzer(): JapaneseMorphemeAnalyzer = mutex.withLock {
        analyzer ?: withContext(Dispatchers.IO) { JapaneseMorphemeAnalyzer(openDictionary()) }.also { analyzer = it }
    }
}

/** 앞 말에 붙여 읽는 것을 한 덩어리로 묶고, 덩어리 사이를 띄운다. */
internal fun transliterateLine(analyzer: JapaneseMorphemeAnalyzer, line: String): String =
    line.split(WHITESPACE)
        .filter { it.isNotEmpty() }
        .flatMap { chunk ->
            analyzer.analyze(chunk).fold(mutableListOf<StringBuilder>()) { groups, morpheme ->
                if (morpheme.attachesToPrevious && groups.isNotEmpty()) groups.last().append(morpheme.reading) else groups += StringBuilder(morpheme.reading)
                groups
            }
        }
        .map { KanaToHangul.convert(it.toString()).trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

// `\s` 는 전각 공백(U+3000)을 잡지 않는다.
private val WHITESPACE = Regex("[\\s\\u3000]+")
