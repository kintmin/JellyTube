package com.kintmin.domain.chord_studio.model

/** 펼친 곡의 한 구간. */
data class SongPart(val kind: SongPartKind, val song: ChordSample.Varied)
