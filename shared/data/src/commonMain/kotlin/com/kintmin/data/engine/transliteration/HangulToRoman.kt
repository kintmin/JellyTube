package com.kintmin.data.engine.transliteration

/**
 * 한글을 국어의 로마자 표기법에 따라 발음대로 옮긴다. 된소리되기는 표기법대로 적지 않는다. 한글 음절이 아닌 문자는 그대로 둔다.
 * 소리만으로 알 수 없는 ㄴ 첨가(학여울 → 항녀울)는 적지 않는다.
 */
internal object HangulToRoman {

    fun convert(text: String): String = SYLLABLES.replace(text) { convertWord(it.value) }

    private class Syllable(var onset: Char, val vowel: Int, var coda: String)

    private fun convertWord(word: String): String {
        val syllables = word.map { ch ->
            val index = ch.code - HANGUL_BASE
            Syllable(ONSETS[index / 588], index % 588 / 28, CODAS[index % 28])
        }
        syllables.forEachIndexed { i, syllable -> join(syllable, syllables.getOrNull(i + 1)) }
        return buildString {
            syllables.forEachIndexed { i, syllable ->
                val afterL = i > 0 && syllables[i - 1].coda == "ㄹ"
                append(if (syllable.onset == 'ㄹ' && afterL) "l" else ONSET_ROMAN.getValue(syllable.onset))
                append(VOWEL_ROMAN[syllable.vowel])
                append(CODA_ROMAN.getValue(syllable.coda))
            }
        }
    }

    /** 받침을 대표음으로 줄이고, 다음 음절의 첫소리와 만나 바뀌는 소리를 둘 다에 적는다. */
    private fun join(current: Syllable, next: Syllable?) {
        if (next == null) {
            current.coda = representative(current.coda)
            return
        }
        palatalize(current, next)
        weakenHieut(current, next)
        aspirate(current, next)
        if (next.onset == 'ㅇ') link(current, next) else assimilate(current, next)
    }

    /** 해돋이 → 해도지, 같이 → 가치, 굳히다 → 구치다 */
    private fun palatalize(current: Syllable, next: Syllable) {
        if (next.vowel != VOWEL_I && next.vowel != VOWEL_YEO) return
        val sound = when {
            next.onset == 'ㅇ' && current.coda == "ㄷ" -> 'ㅈ'
            next.onset == 'ㅇ' && (current.coda == "ㅌ" || current.coda == "ㄹㅌ") -> 'ㅊ'
            next.onset == 'ㅎ' && current.coda == "ㄷ" -> 'ㅊ'
            else -> return
        }
        current.coda = current.coda.dropLast(1)
        next.onset = sound
    }

    /** ㅎ 받침: 좋고 → 조코, 많아 → 마나, 놓는 → 논는 */
    private fun weakenHieut(current: Syllable, next: Syllable) {
        if (!current.coda.endsWith('ㅎ')) return
        val rest = current.coda.dropLast(1)
        val aspirated = ASPIRATED[next.onset]
        current.coda = when {
            aspirated != null -> rest.also { next.onset = aspirated }
            next.onset == 'ㅇ' || next.onset == 'ㅎ' || next.onset == 'ㅅ' -> rest
            else -> rest.ifEmpty { "ㄷ" }
        }
    }

    /** 받침 뒤의 ㅎ: 잡혀 → 자펴, 앉히다 → 안치다, 못해 → 모태 */
    private fun aspirate(current: Syllable, next: Syllable) {
        if (next.onset != 'ㅎ' || current.coda.isEmpty()) return
        val last = if (current.coda.last() == 'ㅈ') 'ㅈ' else representative(current.coda.takeLast(1)).single()
        next.onset = ASPIRATED[last] ?: return
        current.coda = if (current.coda == "ㅂㅅ") "" else current.coda.dropLast(1)
    }

    /** 연음: 없어 → 업서 */
    private fun link(current: Syllable, next: Syllable) {
        if (current.coda.isEmpty() || current.coda == "ㅇ") return
        next.onset = current.coda.last()
        current.coda = current.coda.dropLast(1)
    }

    private fun assimilate(current: Syllable, next: Syllable) {
        // 용언의 ㄺ 은 ㄱ 앞에서 ㄹ 로 읽는다: 맑게 → 말께
        val coda = if (current.coda == "ㄹㄱ" && next.onset == 'ㄱ') "ㄹ" else representative(current.coda)
        val nasal = NASAL[coda]
        when {
            nasal != null && next.onset in "ㄴㅁ" -> current.coda = nasal
            nasal != null && next.onset == 'ㄹ' -> {
                current.coda = nasal
                next.onset = 'ㄴ'
            }
            (coda == "ㅁ" || coda == "ㅇ") && next.onset == 'ㄹ' -> {
                current.coda = coda
                next.onset = 'ㄴ'
            }
            coda == "ㄴ" && next.onset == 'ㄹ' -> current.coda = "ㄹ"
            coda == "ㄹ" && next.onset == 'ㄴ' -> {
                current.coda = coda
                next.onset = 'ㄹ'
            }
            else -> current.coda = coda
        }
    }

    private fun representative(coda: String): String = when (coda) {
        "ㄲ", "ㅋ", "ㄱㅅ", "ㄹㄱ" -> "ㄱ"
        "ㅅ", "ㅆ", "ㅈ", "ㅊ", "ㅌ", "ㅎ" -> "ㄷ"
        "ㅍ", "ㅂㅅ", "ㄹㅍ" -> "ㅂ"
        "ㄴㅈ", "ㄴㅎ" -> "ㄴ"
        "ㄹㅂ", "ㄹㅅ", "ㄹㅌ", "ㄹㅎ" -> "ㄹ"
        "ㄹㅁ" -> "ㅁ"
        else -> coda
    }

    private const val HANGUL_BASE = 0xAC00
    private const val VOWEL_YEO = 6
    private const val VOWEL_I = 20
    private val SYLLABLES = Regex("[가-힣]+")

    private const val ONSETS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"

    /** 겹받침은 두 글자로 풀어 적는다. ㄲ·ㅆ 은 한 소리다. */
    private val CODAS =
        listOf("") + "ㄱ ㄲ ㄱㅅ ㄴ ㄴㅈ ㄴㅎ ㄷ ㄹ ㄹㄱ ㄹㅁ ㄹㅂ ㄹㅅ ㄹㅌ ㄹㅍ ㄹㅎ ㅁ ㅂ ㅂㅅ ㅅ ㅆ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ".split(' ')

    private val ASPIRATED = mapOf('ㄱ' to 'ㅋ', 'ㄷ' to 'ㅌ', 'ㅂ' to 'ㅍ', 'ㅈ' to 'ㅊ')
    private val NASAL = mapOf("ㄱ" to "ㅇ", "ㄷ" to "ㄴ", "ㅂ" to "ㅁ")

    private val ONSET_ROMAN =
        ONSETS.toList().zip("g kk n d tt r m b pp s ss  j jj ch k t p h".split(' ')).toMap()
    private val VOWEL_ROMAN = "a ae ya yae eo e yeo ye o wa wae oe yo u wo we wi yu eu ui i".split(' ')
    private val CODA_ROMAN =
        mapOf("" to "", "ㄱ" to "k", "ㄴ" to "n", "ㄷ" to "t", "ㄹ" to "l", "ㅁ" to "m", "ㅂ" to "p", "ㅇ" to "ng")
}
