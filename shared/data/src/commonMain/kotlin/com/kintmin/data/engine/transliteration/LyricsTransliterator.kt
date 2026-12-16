package com.kintmin.data.engine.transliteration

interface LyricsTransliterator {
    /** 일본어 가사를 한글 음차로 옮긴다. 줄 구조는 그대로 둔다. (예: "君の名前を呼んでいた" → "키미 노 나마에 오 욘데이타") */
    suspend fun transliterateToKorean(text: String): Result<String>
}
