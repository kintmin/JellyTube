package com.kintmin.domain.chord_studio.model

/** 만든 토막을 한 곡으로 펼치는 모양. */
enum class SongForm {
    VERSE_CHORUS,
    TERNARY,

    /** 서른두 마디 형식. */
    AABA,
    RONDO,
    VARIATIONS,

    /** 조를 올려 끝맺는다. */
    KEY_CHANGE,
}
