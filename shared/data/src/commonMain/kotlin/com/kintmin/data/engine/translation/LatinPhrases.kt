package com.kintmin.data.engine.translation

/**
 * 한국어·일본어 곡에서 쉼표와 괄호로 나뉜 조각 가운데 알파벳뿐인 조각이 섞인 줄은 나머지 조각만 [translate] 에
 * 넘기고, 알파벳 조각과 쉼표·괄호는 제자리에 둔다. Firefox 엔진은 그런 줄을 통째로 받으면 영어 문장으로 보고
 * 나머지 언어 부분을 버린다. 알파벳을 쓰는 언어의 곡은 알파벳 조각이 원문이라 나누지 않는다.
 */
internal fun translateKeepingLatinPhrases(
    lines: List<String>,
    source: String,
    translate: (List<String>) -> List<String>,
): List<String> {
    if (source !in NON_LATIN_SOURCES) return translate(lines)
    val split = lines.map { line -> line.splitPhrases().takeIf { it.isMixed() } }
    val requests = lines.zip(split).flatMap { (line, pieces) ->
        pieces?.filter { it.needsTranslation() }?.map { it.trim() } ?: listOf(line)
    }
    val results = translate(requests)
    check(results.size == requests.size) { "번역 결과 줄 수가 다릅니다: 요청 ${requests.size}, 결과 ${results.size}" }
    val translated = results.iterator()
    return split.map { pieces ->
        pieces?.mapIndexed { index, piece ->
            if (!piece.needsTranslation()) piece else piece.replaceTrimmed(translated.next().joinable(pieces, index))
        }?.joinToString("") ?: translated.next()
    }
}

/** 쉼표와 괄호는 저마다 한 조각이다. 이어 붙이면 원문이다. */
private fun String.splitPhrases(): List<String> {
    val pieces = mutableListOf<String>()
    var start = 0
    forEachIndexed { index, char ->
        if (char in DELIMITERS) {
            pieces += substring(start, index)
            pieces += char.toString()
            start = index + 1
        }
    }
    pieces += substring(start)
    return pieces
}

private fun List<String>.isMixed(): Boolean =
    any { it.needsTranslation() } && any { piece -> !piece.needsTranslation() && piece.any { it.isLetter() } }

private fun String.needsTranslation(): Boolean = any { it.isLetter() && it.code > LATIN_END }

private fun String.replaceTrimmed(replacement: String): String =
    takeWhile { it.isWhitespace() } + replacement + takeLastWhile { it.isWhitespace() }

/** 엔진은 조각마다 문장으로 끝맺는다. 뒤에 글이 이어지면 문장 중간이라 그 부호 하나를 뗀다. 말줄임표는 둔다. */
private fun String.joinable(pieces: List<String>, index: Int): String {
    val continues = pieces.drop(index + 1).any { piece -> piece.any { it.isLetterOrDigit() } }
    return if (continues && lastOrNull() in SENTENCE_ENDS && !endsWith("..")) dropLast(1) else this
}

private val NON_LATIN_SOURCES = setOf("ko", "ja")

private val DELIMITERS = setOf(',', '(', ')')

private val SENTENCE_ENDS = setOf('.', '。', ',', '、')

// Latin Extended-B 의 끝. 그 앞까지가 영어와 서유럽 언어가 쓰는 알파벳이다.
private const val LATIN_END = 0x024F
