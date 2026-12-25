package com.kintmin.presentation.ui.melody_edit.vary

import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.presentation.ui.chord_studio.text.ChordText

internal val NoteVariation.text: ChordText
    get() = when (this) {
        NoteVariation.INVERSION -> ChordText(
            name = "위아래 뒤집기",
            term = "반행",
            reason = "올라가던 데서 내려갑니다.",
        )
        NoteVariation.RETROGRADE -> ChordText(
            name = "앞뒤 뒤집기",
            term = "역행",
            reason = "화음마다 거꾸로 부릅니다.",
        )
        NoteVariation.DIMINUTION -> ChordText(
            name = "두 배 빠르게",
            term = "축소",
            reason = "절반 길이로 줄여 두 번 부릅니다.",
        )
        NoteVariation.AUGMENTATION -> ChordText(
            name = "두 배 느리게",
            term = "확대",
            reason = "앞 절반을 두 배로 늘여 부릅니다.",
        )
        NoteVariation.ORNAMENTED -> ChordText(
            name = "꾸미기",
            term = "경과음, 이웃음",
            reason = "사이사이에 음을 더합니다.",
        )
        NoteVariation.THINNED -> ChordText(
            name = "솎아내기",
            term = "음표 생략",
            reason = "여린 박의 음을 뺍니다.",
        )
        NoteVariation.FITTED_TO_CHORDS -> ChordText(
            name = "화음에 맞추기",
            term = "화음음",
            reason = "센박과 긴 음을 화음에 앉힙니다.",
        )
        NoteVariation.OCTAVE_UP -> ChordText(
            name = "한 옥타브 위로",
            term = "8va",
            reason = "이름이 같은 높은 음입니다.",
        )
        NoteVariation.OCTAVE_DOWN -> ChordText(
            name = "한 옥타브 아래로",
            term = "8vb",
            reason = "이름이 같은 낮은 음입니다.",
        )
        NoteVariation.STACCATO -> ChordText(
            name = "짧게 끊기",
            term = "스타카토",
            reason = "절반 길이만 울립니다.",
        )
        NoteVariation.LEGATO -> ChordText(
            name = "길게 잇기",
            term = "레가토",
            reason = "다음 음까지 끌어 잇습니다.",
        )
        NoteVariation.TOP_ONLY -> ChordText(
            name = "맨 윗소리만",
            term = "윗성부",
            reason = "가장 높은 음만 남깁니다.",
        )
        NoteVariation.BOTTOM_ONLY -> ChordText(
            name = "맨 아랫소리만",
            term = "아랫성부",
            reason = "가장 낮은 음만 남깁니다.",
        )
    }
