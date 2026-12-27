package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongPart
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.musictheory.Scale
import com.kintmin.presentation.extension.ChordText

/** [form] 으로 펼친 곡의 [index] 번째 구간. */
internal fun List<SongPart>.textAt(index: Int, form: SongForm): ChordText {
    val part = this[index]
    val text = part.textIn(form)
    return if (part in take(index)) text.copy(reason = "앞에서 부른 그대로 다시 부릅니다.") else text
}

/** 같은 구간도 [form] 에 따라 부르는 이름이 다르다. */
internal fun SongPart.textIn(form: SongForm): ChordText {
    val isSungAsVerses = form == SongForm.VERSE_CHORUS || form == SongForm.KEY_CHANGE
    return when (kind) {
        SongPartKind.INTRO -> ChordText(
            name = "전주",
            term = "인트로",
            reason = "앞부분을 뼈대 음만으로 미리 들려줍니다.",
        )
        SongPartKind.THEME -> ChordText(
            name = if (isSungAsVerses) "절" else "주제",
            term = "A",
            reason = "지금까지 만든 그대로입니다.",
        )
        SongPartKind.CONTRAST -> ChordText(
            name = when (form) {
                SongForm.TERNARY -> "중간부"
                SongForm.AABA -> "브리지"
                SongForm.RONDO -> "첫 에피소드"
                else -> "후렴"
            },
            term = "B",
            reason = "더 높이 부르고 반주를 채웁니다.",
        )
        SongPartKind.EPISODE -> ChordText(
            name = "둘째 에피소드",
            term = "C",
            reason = "또 다른 흐름에서 느긋하게 부릅니다.",
        )
        SongPartKind.LIFTED_CONTRAST -> ChordText(
            name = "반음 올린 후렴",
            term = "B, 전조",
            reason = "후렴을 통째로 반음 위에서 부릅니다.",
        )
        SongPartKind.ORNAMENTED -> {
            val isRich = song.tune?.ornament == TuneOrnament.RICH
            ChordText(
                name = if (isRich) "꾸민 변주" else "덜어 낸 변주",
                term = "변주 1",
                reason = if (isRich) "멜로디의 뼈대 사이를 촘촘히 채웁니다." else "촘촘하던 멜로디를 덜어 냅니다.",
            )
        }
        SongPartKind.OTHER_MODE -> {
            val mode = if ((song.variation.change as? ScaleChange)?.scale == Scale.IONIAN) "장조" else "단조"
            ChordText(
                name = "$mode 변주",
                term = "변주 2",
                reason = "으뜸음은 그대로 두고 ${mode}로 바꿔 부릅니다.",
            )
        }
        SongPartKind.FULLER -> ChordText(
            name = "가득 채운 변주",
            term = "변주 3",
            reason = "멜로디도 반주도 가장 촘촘하고 큽니다.",
        )
        SongPartKind.OUTRO -> ChordText(
            name = "후주",
            term = "아웃트로",
            reason = "으뜸화음을 길게 울려 맺습니다.",
        )
    }
}
