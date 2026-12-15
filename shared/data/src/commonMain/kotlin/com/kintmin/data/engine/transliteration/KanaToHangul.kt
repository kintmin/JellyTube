package com.kintmin.data.engine.transliteration

/**
 * 가나를 "소리 나는 대로" 한글로 옮긴다. 장음은 줄이지 않고(とうきょう → 토우쿄우), か행은 위치와
 * 무관하게 카·키·쿠·케·코이며, 촉음은 ㅅ 받침·발음은 ㄴ 받침이다. 가나가 아닌 문자는 그대로 둔다.
 */
internal object KanaToHangul {

    fun convert(kana: String): String {
        val text = toHiragana(kana)
        val result = StringBuilder()
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val next = text.getOrNull(i + 1)
            val last = result.lastOrNull()
            when {
                ch == 'っ' -> if (last != null && last.isHangulSyllable()) result.setLast(last.withFinal(JONG_S))

                ch == 'ん' -> if (last != null && last.isHangulSyllable()) result.setLast(last.withFinal(JONG_N)) else result.append('응')

                // 장음: 앞 음절의 모음을 한 번 더
                ch == 'ー' -> if (last != null && last.isHangulSyllable()) result.append(compose(CHO_IEUNG, last.vowelIndex()))

                ch in BASE -> {
                    val (cho, jung) = BASE.getValue(ch)
                    val yoon = next?.let { YOON[it] }
                    if (jung == JUNG_I && yoon != null) {
                        result.append(compose(cho, yoon))
                        i++
                    } else {
                        result.append(compose(cho, jung))
                    }
                }

                ch in SMALL_VOWEL -> result.append(SMALL_VOWEL.getValue(ch))

                else -> result.append(ch)
            }
            i++
        }
        return result.toString()
    }

    /** 장음 기호(U+30FC)는 그대로 둔다. */
    private fun toHiragana(text: String): String = buildString(text.length) {
        for (ch in text) append(if (ch in 'ァ'..'ヶ') ch - 0x60 else ch)
    }

    private fun Char.isHangulSyllable() = this in '가'..'힣'

    private fun Char.vowelIndex() = (code - HANGUL_BASE) % 588 / 28

    private fun Char.withFinal(jong: Int): Char = (HANGUL_BASE + (code - HANGUL_BASE) / 28 * 28 + jong).toChar()

    private fun compose(cho: Int, jung: Int): Char = (HANGUL_BASE + (cho * 21 + jung) * 28).toChar()

    private fun StringBuilder.setLast(ch: Char) = set(length - 1, ch)

    private const val HANGUL_BASE = 0xAC00

    // 초성
    private const val G = 0; private const val N = 2; private const val D = 3; private const val R = 5
    private const val M = 6; private const val B = 7; private const val S = 9; private const val CHO_IEUNG = 11
    private const val J = 12; private const val CH = 14; private const val K = 15; private const val T = 16
    private const val P = 17; private const val H = 18

    // 중성
    private const val A = 0; private const val YA = 2; private const val E = 5; private const val O = 8
    private const val WA = 9; private const val YO = 12; private const val U = 13; private const val YU = 17
    private const val EU = 18; private const val JUNG_I = 20

    // 종성
    private const val JONG_N = 4
    private const val JONG_S = 19

    /** 'u' 열은 s·z·ts 계열만 ㅡ, 나머지는 ㅜ. */
    private val BASE: Map<Char, Pair<Int, Int>> = buildMap {
        fun row(kana: String, cho: Int, vowels: List<Int> = listOf(A, JUNG_I, U, E, O)) =
            kana.forEachIndexed { index, ch -> put(ch, cho to vowels[index]) }
        row("あいうえお", CHO_IEUNG)
        row("かきくけこ", K)
        row("がぎぐげご", G)
        row("さしすせそ", S, listOf(A, JUNG_I, EU, E, O))
        row("ざじずぜぞ", J, listOf(A, JUNG_I, EU, E, O))
        row("たちつてと", T)
        put('ち', CH to JUNG_I)
        put('つ', CH to EU)
        row("だぢづでど", D)
        put('ぢ', J to JUNG_I)
        put('づ', J to EU)
        row("なにぬねの", N)
        row("はひふへほ", H)
        row("ばびぶべぼ", B)
        row("ぱぴぷぺぽ", P)
        row("まみむめも", M)
        row("やゆよ", CHO_IEUNG, listOf(YA, YU, YO))
        row("らりるれろ", R)
        put('わ', CHO_IEUNG to WA)
        put('を', CHO_IEUNG to O)
        put('ゐ', CHO_IEUNG to JUNG_I)
        put('ゑ', CHO_IEUNG to E)
        put('ゔ', B to U)
        put('ゕ', K to A)
        put('ゖ', K to E)
    }

    /** 요음: 앞 모라(중성 ㅣ)의 초성에 이 중성을 붙인다. きゃ=캬, しゅ=슈, きょ=쿄 */
    private val YOON = mapOf('ゃ' to YA, 'ゅ' to YU, 'ょ' to YO)

    /** 앞 모라와 결합하지 못한 작은 가나. */
    private val SMALL_VOWEL = mapOf(
        'ぁ' to "아", 'ぃ' to "이", 'ぅ' to "우", 'ぇ' to "에", 'ぉ' to "오",
        'ゃ' to "야", 'ゅ' to "유", 'ょ' to "요",
    )
}
