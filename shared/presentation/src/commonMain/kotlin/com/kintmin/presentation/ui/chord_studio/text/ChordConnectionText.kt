package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.ChordConnection
import com.kintmin.presentation.extension.ChordText

internal val ChordConnection.text: ChordText
    get() = when (this) {
        ChordConnection.FUNCTIONAL_HARMONY -> ChordText(
            name = "익숙하게 돌아오는",
            term = "기능화성",
            reason = "떠났다가 긴장하고 집으로 돌아옵니다.",
        )
        ChordConnection.CHROMATIC_MEDIANT -> ChordText(
            name = "동화처럼 색이 바뀌는",
            term = "장3화음만으로 잇기, 반음계적 중음",
            reason = "밝은 화음뿐인데 조가 계속 바뀐 듯 들립니다. 이웃한 화음끼리 음 하나를 나눠 가집니다.",
        )
        ChordConnection.NEO_RIEMANNIAN -> ChordText(
            name = "한 음씩만 움직이는",
            term = "네오리만 변환",
            reason = "매번 음 하나만 바꿉니다. 건반을 보면 규칙이 보입니다.",
        )
        ChordConnection.PLANING -> ChordText(
            name = "통째로 미끄러지는",
            term = "평행 이동",
            reason = "모양을 그대로 두고 옮깁니다. 4도 화음이나 클러스터도 이을 수 있습니다.",
        )
        ChordConnection.VOICE_LEADING -> ChordText(
            name = "뭉쳤다가 풀리는",
            term = "성부 진행",
            reason = "뭉친 음이 조금씩 벌어지며 장3화음에 닿습니다.",
        )
        ChordConnection.TWELVE_TONE -> ChordText(
            name = "열두 음을 한 번씩만 쓰는",
            term = "12음 기법의 생각",
            reason = "네 화음이 열두 음을 겹치지 않고 모두 씁니다. 하나하나는 평범한 3화음입니다.",
        )
    }

internal val ChordConnection.progression: String
    get() = when (this) {
        ChordConnection.FUNCTIONAL_HARMONY -> "C Am F G C"
        ChordConnection.CHROMATIC_MEDIANT -> "C A♭ E C"
        ChordConnection.NEO_RIEMANNIAN -> "C Cm A♭ Fm F"
        ChordConnection.PLANING -> "4도 화음 다섯 번"
        ChordConnection.VOICE_LEADING -> "클러스터에서 C까지"
        ChordConnection.TWELVE_TONE -> "C Dm F♯ G♯m"
    }
