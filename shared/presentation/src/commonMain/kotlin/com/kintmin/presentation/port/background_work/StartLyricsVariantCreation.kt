package com.kintmin.presentation.port.background_work

import com.kintmin.domain.lyrics.model.LyricsVariant

/** 가사 번역·음차 변형 생성을 백그라운드 작업으로 넘기고, 끝날 때까지 기다린다. 기다리다 취소돼도 작업은 계속된다. */
interface StartLyricsVariantCreation {

    suspend operator fun invoke(
        audioMediaId: Int,
        lyricFileFullPath: String,
        variant: LyricsVariant,
    )
}
