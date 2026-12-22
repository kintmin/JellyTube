package com.kintmin.data.engine.transliteration

/**
 * 가나를 헵번식 자음의 로마자로 옮긴다. 부를 때 음절 수가 맞도록 장음은 줄이지 않는다(とうきょう → toukyou).
 * 가나가 아닌 문자는 그대로 둔다.
 */
internal object KanaToRoman {

    fun convert(kana: String): String {
        val text = toHiragana(kana)
        val result = StringBuilder()
        var doubled = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch == 'っ') {
                doubled = true
                i++
                continue
            }
            val base = BASE[ch]
            if (base == null) {
                // 장음: 앞 모음을 한 번 더
                if (ch == 'ー') result.lastOrNull()?.takeIf { it in VOWELS }?.let(result::append) else result.append(ch)
                doubled = false
                i++
                continue
            }
            val combined = text.getOrNull(i + 1)?.let { combine(ch, base, it) }
            val syllable = combined ?: base
            if (doubled && syllable.first() !in VOWELS) result.append(if (syllable.startsWith("ch")) 't' else syllable.first())
            // 붙여 쓰면 な행이나 にゃ행으로 읽힌다.
            if (syllable.first() in "aiueoy" && text.getOrNull(i - 1) == 'ん') result.append('\'')
            result.append(syllable)
            doubled = false
            i += if (combined == null) 1 else 2
        }
        return result.toString()
    }

    /** 작은 가나가 앞 글자와 한 음절을 이루면 그 음절. */
    private fun combine(ch: Char, base: String, small: Char): String? {
        YOON[small]?.let { vowel ->
            return when {
                base in PALATAL -> base.dropLast(1) + vowel
                base.length > 1 && base.endsWith('i') -> base.dropLast(1) + "y" + vowel
                ch in "てでふゔ" -> base.dropLast(1) + "y" + vowel
                else -> null
            }
        }
        val vowel = SMALL_VOWEL[small] ?: return null
        return when {
            ch == 'う' && vowel != 'u' -> "w$vowel"
            ch == 'い' && vowel == 'e' -> "ye"
            ch in "くぐ" && vowel != 'u' -> base.dropLast(1) + "w" + vowel
            ch in "ふゔつ" && vowel != 'u' -> base.dropLast(1) + vowel
            ch in "てですず" && vowel == 'i' -> base.dropLast(1) + vowel
            ch in "とど" && vowel == 'u' -> base.dropLast(1) + vowel
            base in PALATAL && vowel == 'e' -> base.dropLast(1) + vowel
            else -> null
        }
    }

    private const val VOWELS = "aiueo"
    private val PALATAL = setOf("shi", "chi", "ji")
    private val YOON = mapOf('ゃ' to 'a', 'ゅ' to 'u', 'ょ' to 'o')
    private val SMALL_VOWEL = mapOf('ぁ' to 'a', 'ぃ' to 'i', 'ぅ' to 'u', 'ぇ' to 'e', 'ぉ' to 'o')

    private val BASE: Map<Char, String> = buildMap {
        fun row(kana: String, romans: String) = kana.toList().zip(romans.split(' ')).forEach { (ch, roman) -> put(ch, roman) }
        row("あいうえお", "a i u e o")
        row("かきくけこ", "ka ki ku ke ko")
        row("がぎぐげご", "ga gi gu ge go")
        row("さしすせそ", "sa shi su se so")
        row("ざじずぜぞ", "za ji zu ze zo")
        row("たちつてと", "ta chi tsu te to")
        row("だぢづでど", "da ji zu de do")
        row("なにぬねの", "na ni nu ne no")
        row("はひふへほ", "ha hi fu he ho")
        row("ばびぶべぼ", "ba bi bu be bo")
        row("ぱぴぷぺぽ", "pa pi pu pe po")
        row("まみむめも", "ma mi mu me mo")
        row("やゆよ", "ya yu yo")
        row("らりるれろ", "ra ri ru re ro")
        row("わをゐゑん", "wa o i e n")
        row("ゔゕゖゎ", "vu ka ke wa")
        // 앞 글자와 한 음절을 이루지 못한 작은 가나
        row("ぁぃぅぇぉゃゅょ", "a i u e o ya yu yo")
    }
}
