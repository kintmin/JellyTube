package com.kintmin.presentation.extension

internal fun String.toKoreanParts(): List<Korean> = filterNot { it.isWhitespace() }.map { Korean(it) }

internal fun String.matchKorean(query: String): Boolean {
    // 검색어가 비면 원문을 분해하지 않는다. 걸러낼 것이 없는데도 목록 전체를 분해하게 된다.
    val queryParts = query.toKoreanParts()
    if (queryParts.isEmpty()) return true

    return toKoreanParts().matchKorean(queryParts)
}

/** 분해 결과를 들고 있는 쪽이 쓴다. 글자마다 목록 전체를 훑는 자리에서는 이쪽으로 비교한다. */
internal fun List<Korean>.matchKorean(queryParts: List<Korean>): Boolean {
    if (queryParts.isEmpty()) return true

    return (0..size - queryParts.size).any { start ->
        queryParts.indices.all { offset -> this[start + offset].matches(queryParts[offset]) }
    }
}

private fun Korean.matches(queryChar: Korean): Boolean =
    initialConsonant == queryChar.initialConsonant &&
        (queryChar.medialVowel == null || queryChar.medialVowel == medialVowel) &&
        (queryChar.finalConsonant == null || queryChar.finalConsonant == finalConsonant)

internal data class Korean(val completedKorean: Char) {
    val initialConsonant: Char
    val medialVowel: Char?
    val finalConsonant: Char?

    init {
        val (initial, medial, final) = splitKorean(completedKorean)
        this.initialConsonant = initial
        this.medialVowel = medial
        this.finalConsonant = final
    }

    companion object {
        private const val INITIAL_LIST = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
        private const val MEDIAL_LIST = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
        private const val FINAL_LIST = " ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ"

        fun splitKorean(char: Char): Triple<Char, Char?, Char?> {
            val code = char.code
            return if (code in 0xAC00..0xD7A3) {
                val base = code - 0xAC00
                val initialIndex = base / (21 * 28)
                val medialIndex = (base % (21 * 28)) / 28
                val finalIndex = base % 28

                val initial = INITIAL_LIST[initialIndex]
                val medial = MEDIAL_LIST[medialIndex]
                val finalChar = if (finalIndex == 0) null else FINAL_LIST[finalIndex]

                Triple(initial, medial, finalChar)
            } else {
                Triple(char.lowercaseChar(), null, null)
            }
        }
    }
}