package com.kintmin.data.engine.transliteration

interface LyricsTransliterator {
    /**
     * 한국어나 일본어 가사를 소리 나는 대로 한글 또는 로마자로 옮긴다. 줄 구조는 그대로 둔다.
     * (예: "君の名前を呼んでいた" → "키미 노 나마에 오 욘데이타" / "kimi no namae o yondeita")
     */
    suspend fun transliterate(text: String, toHangul: Boolean): Result<String>
}
