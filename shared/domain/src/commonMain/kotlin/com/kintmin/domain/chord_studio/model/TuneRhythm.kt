package com.kintmin.domain.chord_studio.model

/** 가락이 마디 안에서 움직이는 리듬. */
enum class TuneRhythm {
    LONG,

    /** 마디의 첫 음이 위에서 기대었다가 내려앉는다. */
    SIGH,
    TALK,
    BOUNCE,

    /** 센박보다 앞당겨 치고 끈다. */
    PUSH,
    RUN,
    FANFARE,
    SPARSE,
    SNEAK,
    DOTTED,
}
