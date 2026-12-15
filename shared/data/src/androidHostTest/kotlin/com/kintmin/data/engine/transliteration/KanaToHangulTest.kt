package com.kintmin.data.engine.transliteration

import org.junit.Assert.assertEquals
import org.junit.Test

class KanaToHangulTest {

    @Test
    fun readsAsSoundedWithoutShorteningLongVowels() {
        assertEquals("토우쿄우", KanaToHangul.convert("とうきょう"))
        assertEquals("삿포로", KanaToHangul.convert("さっぽろ"))
        assertEquals("키미노나마에", KanaToHangul.convert("きみのなまえ"))
    }

    @Test
    fun katakana_isReadLikeHiragana_andLongMarkRepeatsVowel() {
        assertEquals("코오히이", KanaToHangul.convert("コーヒー"))
        assertEquals("캬류", KanaToHangul.convert("キャリュ"))
    }

    @Test
    fun rareKana_areReadToo_insteadOfLeftAsKana() {
        assertEquals("부아이오린", KanaToHangul.convert("ヴァイオリン"))
        assertEquals("이에", KanaToHangul.convert("ゐゑ"))
        assertEquals("카케", KanaToHangul.convert("ヵヶ"))
    }

    @Test
    fun strayMarks_andNonKana() {
        assertEquals("응", KanaToHangul.convert("ん"))
        assertEquals("아", KanaToHangul.convert("ぁ"))
        assertEquals("", KanaToHangul.convert("っ"))
        assertEquals("I 러브", KanaToHangul.convert("I 러브"))
    }
}
