package com.kintmin.data.engine.transliteration

import org.junit.Assert.assertEquals
import org.junit.Test

class HangulToRomanTest {

    private fun assertRoman(vararg expected: Pair<String, String>) {
        assertEquals(expected.toMap(), expected.associate { (hangul, _) -> hangul to HangulToRoman.convert(hangul) })
    }

    /** 국어의 로마자 표기법(문화체육관광부 고시)의 용례다. */
    @Test
    fun followsOfficialExamples() = assertRoman(
        "구미" to "gumi",
        "영동" to "yeongdong",
        "백암" to "baegam",
        "옥천" to "okcheon",
        "합덕" to "hapdeok",
        "호법" to "hobeop",
        "월곶" to "wolgot",
        "벚꽃" to "beotkkot",
        "한밭" to "hanbat",
        "구리" to "guri",
        "칠곡" to "chilgok",
        "울릉" to "ulleung",
        "대관령" to "daegwallyeong",
        "백마" to "baengma",
        "종로" to "jongno",
        "왕십리" to "wangsimni",
        "별내" to "byeollae",
        "신라" to "silla",
        "해돋이" to "haedoji",
        "같이" to "gachi",
        "굳히다" to "guchida",
        "좋고" to "joko",
        "놓다" to "nota",
        "잡혀" to "japyeo",
        "낳지" to "nachi",
        "압구정" to "apgujeong",
        "낙동강" to "nakdonggang",
    )

    @Test
    fun doubleCodas_followPronunciation() = assertRoman(
        "없어" to "eopseo",
        "있어" to "isseo",
        "많아" to "mana",
        "않는" to "anneun",
        "잃는" to "illeun",
        "앉히다" to "anchida",
        "읽고" to "ilgo",
        "밝은" to "balgeun",
        "삶" to "sam",
        "못해" to "motae",
    )

    @Test
    fun soundsDoNotCrossSpaces_andOthersAreKept() = assertRoman(
        "옷 안에 baby ♪" to "ot ane baby ♪",
    )
}
