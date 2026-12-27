package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import com.kintmin.presentation.extension.ChordText
import com.kintmin.presentation.extension.symbol

internal val SongTheme.label: String
    get() = when (this) {
        SongTheme.RAINY_WINDOW -> "비 오는 창가"
        SongTheme.FIRST_SNOW -> "첫눈 오는 아침"
        SongTheme.SUMMER_FESTIVAL -> "여름 축제"
        SongTheme.OLD_PHOTO -> "오래된 사진"
        SongTheme.LAST_BATTLE -> "마지막 싸움"
        SongTheme.NIGHT_DRIVE -> "밤 도시 드라이브"
        SongTheme.UNDERWATER_DREAM -> "물속의 꿈"
        SongTheme.MIDNIGHT_HALLWAY -> "한밤의 복도"
    }

internal val SongTheme.mood: String
    get() = when (this) {
        SongTheme.RAINY_WINDOW -> "슬프고 잔잔합니다."
        SongTheme.FIRST_SNOW -> "맑고 설렙니다."
        SongTheme.SUMMER_FESTIVAL -> "신나고 밝습니다."
        SongTheme.OLD_PHOTO -> "그립고 포근합니다."
        SongTheme.LAST_BATTLE -> "긴장되고 웅장합니다."
        SongTheme.NIGHT_DRIVE -> "서늘하고 세련됐습니다."
        SongTheme.UNDERWATER_DREAM -> "몽환적이고 떠 있는 듯합니다."
        SongTheme.MIDNIGHT_HALLWAY -> "무섭고 낯섭니다."
    }

/** 테마를 [song] 으로 들려줄 때 부르는 말. */
internal fun SongTheme.textOf(song: ChordSample.Varied): ChordText = ChordText(
    name = label,
    term = (listOfNotNull(song.progression.tonality?.label) + song.variation.techniques.map { it.text.term }).joinToString(),
    reason = "$mood ${song.tune?.let { "${it.text.name} 멜로디를 얹습니다." } ?: "${song.openingChords}부터 깝니다."}",
)

/** 이미 있는 멜로디에 까는 화음은 테마마다 달라, 무엇이 다른지 첫 화음 몇 개로 알린다. */
private val ChordSample.Varied.openingChords: String get() = progression.chords.take(4).joinToString { it.label }

private val Tonality.label: String
    get() = when (scale) {
        Scale.IONIAN -> "${tonic.symbol}장조"
        Scale.AEOLIAN -> "${tonic.symbol}단조"
        else -> "${tonic.symbol} ${scale.text.term}"
    }

/** 느낌을 고르지 않는 동안 무엇의 느낌을 따르는지. */
internal fun inheritedFeelingText(theme: SongTheme?): String =
    if (theme == null) "첫 화음의 느낌을 이어 갑니다." else "${theme.label} 느낌을 이어 갑니다."
