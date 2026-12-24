package com.kintmin.domain.chord_studio.model

/** 곡 전체가 그리는 장면. [feeling] 은 화음을 더 잇거나 멜로디를 다시 고를 때 따를 느낌이다. */
enum class SongTheme(val feeling: ChordFeeling) {
    RAINY_WINDOW(ChordFeeling.SAD),
    FIRST_SNOW(ChordFeeling.BRIGHT),
    SUMMER_FESTIVAL(ChordFeeling.BRIGHT),
    OLD_PHOTO(ChordFeeling.NOSTALGIC),
    LAST_BATTLE(ChordFeeling.TENSE),
    NIGHT_DRIVE(ChordFeeling.COOL),
    UNDERWATER_DREAM(ChordFeeling.DREAMY),
    MIDNIGHT_HALLWAY(ChordFeeling.SCARY),
    ;

    /** 먼저 들려줄 것이 앞에 있다. */
    val flows: List<ThemeFlow> get() = ThemeFlow.entries.filter { it.theme == this }
}
