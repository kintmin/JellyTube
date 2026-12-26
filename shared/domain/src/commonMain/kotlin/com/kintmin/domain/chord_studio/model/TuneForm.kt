package com.kintmin.domain.chord_studio.model

/** 어느 마디의 리듬을 되풀이하고 어디서 맺는가. */
enum class TuneForm {
    /** 앞 반은 열어 두고, 같은 생각으로 다시 시작한 뒤 반은 맺는다. */
    PERIOD,

    /** 생각을 두 번 말하고 몰아가다 맺는다. */
    SENTENCE,

    /** 생각을 떠났다가 돌아온다. */
    AABA,
}
