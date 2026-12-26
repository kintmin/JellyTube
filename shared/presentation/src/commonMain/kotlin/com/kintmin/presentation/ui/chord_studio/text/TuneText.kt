package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.SkeletonNote
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.chord_studio.rule.MIN_BARS_IN_CONTOUR
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.ChordText
import com.kintmin.presentation.extension.label

/** '말하듯 내려앉는' 처럼 리듬과 굴곡을 이어 부르는 말. 굴곡이 드러나지 않게 짧으면 리듬으로만 부른다. */
internal val Tune.text: ChordText
    get() {
        if (skeleton.size < MIN_BARS_IN_CONTOUR) return rhythm.text
        val (name, term) = contour.text
        return rhythm.text.copy(name = "${rhythm.text.name} $name", term = "${rhythm.text.term}, $term")
    }

internal val TuneRhythm.text: ChordText
    get() = when (this) {
        TuneRhythm.LONG -> ChordText(
            name = "노래하듯",
            term = "칸타빌레",
            reason = "긴 음을 이어 숨 쉬듯 부릅니다.",
        )
        TuneRhythm.SIGH -> ChordText(
            name = "한숨 쉬듯",
            term = "한숨 동기",
            reason = "마디의 첫 음이 한 걸음 위에서 기대었다가 내려앉습니다.",
        )
        TuneRhythm.TALK -> ChordText(
            name = "말하듯",
            term = "파를란도",
            reason = "반 박 쉬고 들어와 같은 음을 말하는 억양처럼 되풀이합니다.",
        )
        TuneRhythm.BOUNCE -> ChordText(
            name = "통통 튀듯",
            term = "스타카토",
            reason = "같은 음을 두 번씩 딛고 뛰어오르며 짧게 끊습니다.",
        )
        TuneRhythm.PUSH -> ChordText(
            name = "밀고 나가듯",
            term = "당김음",
            reason = "센박보다 앞당겨 치고 끌어 앞으로 밀려 갑니다.",
        )
        TuneRhythm.RUN -> ChordText(
            name = "달리듯",
            term = "8분음표 연속",
            reason = "짧은 음으로 잇달아 오르내립니다.",
        )
        TuneRhythm.FANFARE -> ChordText(
            name = "외치듯",
            term = "팡파르",
            reason = "같은 음을 힘주어 되풀이하고 화음의 음으로 뛰어오릅니다.",
        )
        TuneRhythm.SPARSE -> ChordText(
            name = "띄엄띄엄",
            term = "긴 음표와 쉼표",
            reason = "긴 음 하나를 놓고 오래 쉽니다.",
        )
        TuneRhythm.SNEAK -> ChordText(
            name = "살금살금",
            term = "미스테리오소",
            reason = "짧게 끊은 음과 쉼이 번갈아 나와 발소리를 죽인 듯합니다.",
        )
        TuneRhythm.DOTTED -> ChordText(
            name = "깡충깡충",
            term = "점음표 리듬",
            reason = "긴 음 뒤에 짧은 음이 바짝 붙어 뜁니다.",
        )
    }

internal val TuneContour.text: ChordText
    get() = when (this) {
        TuneContour.ARCH -> ChordText(
            name = "올랐다 내려오는",
            term = "아치형 선율",
            reason = "가운데에서 가장 높이 올랐다가 내려와 맺습니다. 서양 민요에 흔한 모양입니다.",
        )
        TuneContour.FALL -> ChordText(
            name = "내려앉는",
            term = "하행 선율",
            reason = "높은 데서 시작해 차츰 내려옵니다.",
        )
        TuneContour.RISE -> ChordText(
            name = "올라가는",
            term = "상행 선율",
            reason = "낮은 데서 시작해 차츰 올라갑니다.",
        )
        TuneContour.WAVE -> ChordText(
            name = "물결치는",
            term = "물결형 선율",
            reason = "마디마다 오르내리기를 되풀이합니다.",
        )
        TuneContour.STAY -> ChordText(
            name = "머무는",
            term = "수평형 선율",
            reason = "한자리 가까이에 머뭅니다. 길게 이으면 맺기 전에 한 번 솟습니다.",
        )
        TuneContour.SOAR -> ChordText(
            name = "높이 부르는",
            term = "높은 테시투라",
            reason = "높은 데서 시작해 끝까지 높이 머뭅니다. 팝의 후렴에 흔한 모양입니다.",
        )
    }

internal val TuneForm.text: ChordText
    get() = when (this) {
        TuneForm.PERIOD -> ChordText(
            name = "묻고 답하기",
            term = "피리어드",
            reason = "앞 절반을 열어 둔 채 멈추고, 같은 리듬으로 다시 시작해 뒤 절반에서 맺습니다.",
        )
        TuneForm.SENTENCE -> ChordText(
            name = "몰아가기",
            term = "센텐스",
            reason = "같은 리듬을 두 번 들려준 뒤 맺을 때까지 몰아갑니다.",
        )
        TuneForm.AABA -> ChordText(
            name = "떠났다 돌아오기",
            term = "AABA 형식",
            reason = "같은 리듬을 두 번 들려주고, 다른 리듬으로 떠났다가 처음으로 돌아옵니다.",
        )
    }

internal val TuneOrnament.label: String
    get() = when (this) {
        TuneOrnament.SKELETON_ONLY -> "뼈대만"
        TuneOrnament.NORMAL -> "보통"
        TuneOrnament.RICH -> "많이"
    }

internal val TuneOrnament.description: String
    get() = when (this) {
        TuneOrnament.SKELETON_ONLY -> "마디마다 뼈대 음 하나만 부릅니다."
        TuneOrnament.NORMAL -> "뼈대 음 사이를 리듬대로 채웁니다."
        TuneOrnament.RICH -> "경과음과 이웃음까지 넣어 촘촘히 채웁니다."
    }

/** 같은 건반도 화음에 따라 미♭ 이나 레♯ 으로 부르므로 [chord] 의 이름을 따른다. 변주가 바꾼 음은 흔한 이름으로 부른다. */
internal fun SkeletonNote.labelIn(chord: Chord): String =
    (chord.notes + PitchName.COMMON).first { it.pitchClass == midi % SEMITONES_PER_OCTAVE }.label
