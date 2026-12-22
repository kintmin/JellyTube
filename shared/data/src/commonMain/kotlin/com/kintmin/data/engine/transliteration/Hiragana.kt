package com.kintmin.data.engine.transliteration

/** 장음 기호(U+30FC)는 그대로 둔다. */
internal fun toHiragana(text: String): String = buildString(text.length) {
    for (ch in text) append(if (ch in 'ァ'..'ヶ') ch - 0x60 else ch)
}
