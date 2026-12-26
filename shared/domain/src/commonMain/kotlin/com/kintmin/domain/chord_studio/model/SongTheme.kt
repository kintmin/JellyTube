package com.kintmin.domain.chord_studio.model

/** 곡 전체가 그리는 장면. [feelings] 의 첫 번째가 화음을 더 잇거나 멜로디를 다시 고를 때 따를 대표 느낌이다. */
enum class SongTheme(vararg feelings: ChordFeeling) {
    RAINY_WINDOW(ChordFeeling.SAD),
    FIRST_SNOW(ChordFeeling.BRIGHT),
    SUMMER_FESTIVAL(ChordFeeling.BRIGHT),
    OLD_PHOTO(ChordFeeling.NOSTALGIC, ChordFeeling.COZY),
    LAST_BATTLE(ChordFeeling.TENSE, ChordFeeling.GRAND),
    NIGHT_DRIVE(ChordFeeling.COOL),
    UNDERWATER_DREAM(ChordFeeling.DREAMY),
    MIDNIGHT_HALLWAY(ChordFeeling.SCARY, ChordFeeling.STRANGE),
    ;

    val feelings: List<ChordFeeling> = feelings.asList()

    val feeling: ChordFeeling get() = feelings.first()

    /** 먼저 들려줄 것이 앞에 있다. */
    val flows: List<ThemeFlow> get() = ThemeFlow.entries.filter { it.theme == this }
}
