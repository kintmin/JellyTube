package com.kintmin.data.engine.transliteration

import org.junit.Assert.assertEquals
import org.junit.Test

class KanaToRomanTest {

    @Test
    fun longVowels_areNotShortened() {
        assertEquals("toukyou", KanaToRoman.convert("とうきょう"))
        assertEquals("raamen", KanaToRoman.convert("ラーメン"))
    }

    @Test
    fun smallTsu_doublesNextConsonant() {
        assertEquals("sapporo", KanaToRoman.convert("さっぽろ"))
        assertEquals("matcha", KanaToRoman.convert("まっちゃ"))
        assertEquals("zasshi", KanaToRoman.convert("ざっし"))
        assertEquals("a", KanaToRoman.convert("あっ"))
    }

    @Test
    fun n_isSeparatedFromFollowingVowelAndY() {
        assertEquals("konnichi", KanaToRoman.convert("こんにち"))
        assertEquals("ren'ai", KanaToRoman.convert("れんあい"))
        assertEquals("kon'ya", KanaToRoman.convert("こんや"))
    }

    @Test
    fun smallKana_formsOneSyllable() {
        assertEquals("shuukyaku", KanaToRoman.convert("しゅうきゃく"))
        assertEquals("paatii", KanaToRoman.convert("パーティー"))
        assertEquals("fantajii", KanaToRoman.convert("ファンタジー"))
        assertEquals("chenji", KanaToRoman.convert("チェンジ"))
        assertEquals("vaiorin", KanaToRoman.convert("ヴァイオリン"))
        assertEquals("nee", KanaToRoman.convert("ねぇ"))
    }

    @Test
    fun nonKana_isKept() {
        assertEquals("I 君 o", KanaToRoman.convert("I 君 を"))
    }
}
