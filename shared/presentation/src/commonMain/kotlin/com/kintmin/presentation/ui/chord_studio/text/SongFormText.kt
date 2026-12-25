package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.presentation.extension.ChordText

internal val SongForm.text: ChordText
    get() = when (this) {
        SongForm.VERSE_CHORUS -> ChordText(
            name = "절과 후렴",
            term = "ABAB",
            reason = "절과 후렴을 번갈아 두 번 부릅니다. 팝에 흔한 모양입니다.",
        )
        SongForm.TERNARY -> ChordText(
            name = "갔다가 돌아오기",
            term = "ABA, 세도막 형식",
            reason = "다른 데로 갔다가 처음으로 돌아와 맺습니다. 쇼팽의 녹턴에 흔한 모양입니다.",
        )
        SongForm.AABA -> ChordText(
            name = "한 번 벗어나기",
            term = "AABA, 32마디 형식",
            reason = "같은 것을 두 번 들려주고, 한 번 벗어났다가 돌아옵니다. 재즈 스탠더드에 흔한 모양입니다.",
        )
        SongForm.RONDO -> ChordText(
            name = "자꾸 돌아오기",
            term = "ABACA, 론도",
            reason = "처음 것이 사이사이 다시 나옵니다. 베토벤의 '엘리제를 위하여'가 이 모양입니다.",
        )
        SongForm.VARIATIONS -> ChordText(
            name = "주제와 변주",
            term = "변주곡 형식",
            reason = "처음 것을 꾸미고, 장조와 단조를 바꾸고, 채워 가며 되풀이합니다. 모차르트의 '작은 별' 변주곡이 이 모양입니다.",
        )
        SongForm.KEY_CHANGE -> ChordText(
            name = "조 올려 끝내기",
            term = "ABABB, 전조",
            reason = "마지막 후렴을 반음 올려 한 번 더 부릅니다. 팝과 발라드에서 끝을 벅차게 할 때 씁니다.",
        )
    }
