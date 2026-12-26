package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.presentation.extension.ChordText

internal val ChordPattern.text: ChordText
    get() = when (this) {
        ChordPattern.BLOCK -> ChordText(
            name = "한 번에",
            term = "블록 코드",
            reason = "화음의 음을 한꺼번에 누릅니다.",
        )
        ChordPattern.UPWARD -> ChordText(
            name = "위로 펼치기",
            term = "상승 아르페지오",
            reason = "아래에서 위로만 올라갑니다.",
        )
        ChordPattern.DOWNWARD -> ChordText(
            name = "아래로 펼치기",
            term = "하강 아르페지오",
            reason = "위에서 아래로만 내려옵니다.",
        )
        ChordPattern.UP_AND_DOWN -> ChordText(
            name = "오르내리기",
            term = "아르페지오",
            reason = "올라갔다가 되돌아옵니다.",
        )
        ChordPattern.ALBERTI_BASS -> ChordText(
            name = "낮고 높게 오가기",
            term = "알베르티 베이스",
            reason = "왼손이 낮은 음, 높은 음, 가운데 음, 높은 음 순서로 짚습니다.",
        )
        ChordPattern.PRELUDE -> ChordText(
            name = "한 모양으로 펼치기",
            term = "바로크식 분산화음",
            reason = "화음이 바뀌어도 펼치는 모양을 그대로 되풀이합니다.",
        )
        ChordPattern.NOCTURNE -> ChordText(
            name = "넓게 흐르기",
            term = "녹턴 반주",
            reason = "왼손이 두 옥타브를 넓게 오르내립니다.",
        )
        ChordPattern.PULSE -> ChordText(
            name = "두드리기",
            term = "화음 반복",
            reason = "같은 화음을 짧게 끊어 칩니다.",
        )
        ChordPattern.INVERSIONS -> ChordText(
            name = "자리 바꾸기",
            term = "전위",
            reason = "맨 아래 음을 위로 올리며 같은 화음을 옮겨 칩니다.",
        )
        ChordPattern.PEDAL_POINT -> ChordText(
            name = "저음 붙잡기",
            term = "페달 포인트",
            reason = "화음이 바뀌어도 첫 화음의 저음이 계속 울립니다.",
        )
        ChordPattern.CANON -> ChordText(
            name = "돌림노래",
            term = "캐논",
            reason = "한 성부가 먼저 가고 다른 성부가 똑같이 뒤따릅니다.",
        )
        ChordPattern.CONTRARY_MOTION -> ChordText(
            name = "반대로 벌어지기",
            term = "대위법, 반진행",
            reason = "위 성부가 올라가는 만큼 아래 성부가 내려갔다가 다시 만납니다.",
        )
        ChordPattern.CHIP_ARPEGGIO -> ChordText(
            name = "빠르게 굴리기",
            term = "칩튠 아르페지오",
            reason = "옛 게임기가 한 채널로 화음을 내던 방법입니다.",
        )
        ChordPattern.PASSING_TONES -> ChordText(
            name = "사이를 채우기",
            term = "경과음",
            reason = "화음의 음과 음 사이를 지나가는 음으로 잇습니다.",
        )
        ChordPattern.NEIGHBOR_TONES -> ChordText(
            name = "옆 음을 다녀오기",
            term = "이웃음",
            reason = "바로 옆 음에 갔다가 돌아옵니다.",
        )
        ChordPattern.TRILL -> ChordText(
            name = "떨기",
            term = "트릴, 꾸밈음",
            reason = "윗음을 빠르게 오가며 꾸밉니다.",
        )
        ChordPattern.OMITTED_THIRD -> ChordText(
            name = "가운데 비우기",
            term = "음표 생략",
            reason = "밝고 어두움을 가르는 3도를 뺍니다.",
        )
        ChordPattern.ADDITIVE_PROCESS -> ChordText(
            name = "하나씩 늘리기",
            term = "가산 과정, 미니멀리즘",
            reason = "한 음, 두 음, 세 음으로 모양이 자랍니다.",
        )
        ChordPattern.SUBTRACTIVE_PROCESS -> ChordText(
            name = "하나씩 줄이기",
            term = "감산 과정, 미니멀리즘",
            reason = "전체에서 한 음씩 사라집니다.",
        )
        ChordPattern.RETROGRADE -> ChordText(
            name = "거꾸로 가기",
            term = "역행",
            reason = "마지막 음부터 거꾸로 연주합니다.",
        )
        ChordPattern.MELODIC_INVERSION -> ChordText(
            name = "뒤집기",
            term = "반행",
            reason = "올라가던 만큼 내려가고 내려가던 만큼 올라갑니다.",
        )
        ChordPattern.AUGMENTATION -> ChordText(
            name = "두 배로 늘리기",
            term = "확대",
            reason = "음의 길이를 모두 두 배로 늘립니다.",
        )
        ChordPattern.DIMINUTION -> ChordText(
            name = "절반으로 줄이기",
            term = "축소",
            reason = "음의 길이를 모두 절반으로 줄여 두 번 연주합니다.",
        )
        ChordPattern.FRAGMENTATION -> ChordText(
            name = "일부만 떼어 되풀이하기",
            term = "동기 분할",
            reason = "가락에서 앞의 두 음만 떼어 되풀이합니다.",
        )
        ChordPattern.SEQUENCE -> ChordText(
            name = "한 걸음 옮겨 되풀이하기",
            term = "모방 진행",
            reason = "전체를 온음 위로 옮겨 다시 연주합니다.",
        )
        ChordPattern.CHACONNE -> ChordText(
            name = "같은 저음 위에서 자라기",
            term = "샤콘",
            reason = "같은 진행을 세 번 되풀이하며 점점 촘촘해집니다.",
        )
        ChordPattern.CALL_AND_RESPONSE -> ChordText(
            name = "묻고 답하기",
            term = "콜 앤드 리스폰스",
            reason = "멜로디가 쉬거나 끄는 자리에서, 방금 부른 가락의 끝을 낮은 데서 받아 대답합니다.",
        )
        ChordPattern.OFF_BEAT -> ChordText(
            name = "엇박으로 치기",
            term = "오프비트",
            reason = "화음이 박과 박 사이에 들어갑니다.",
        )
        ChordPattern.ANTICIPATION -> ChordText(
            name = "당겨 치기",
            term = "당김음, 푸시",
            reason = "다음 화음을 반 박 먼저 쳐서 마디 너머로 끕니다. 베이스는 제 박을 지킵니다.",
        )
        ChordPattern.SWING -> ChordText(
            name = "흔들기",
            term = "스윙",
            reason = "앞은 길고 뒤는 짧게 칩니다.",
        )
        ChordPattern.CHARLESTON -> ChordText(
            name = "두 번 치고 비우기",
            term = "찰스턴 리듬",
            reason = "첫 박에 짧게, 둘째 박의 뒤쪽에 길게 칩니다. 남는 자리는 멜로디와 베이스에 내줍니다.",
        )
        ChordPattern.TRESILLO -> ChordText(
            name = "셋, 셋, 둘",
            term = "3-3-2 리듬, 트레시요",
            reason = "여덟 칸을 셋, 셋, 둘로 나눠 세 번 칩니다.",
        )
        ChordPattern.COMPOUND_METER -> ChordText(
            name = "셋씩 굴리기",
            term = "겹박자, 12/8이나 9/8",
            reason = "한 박을 셋으로 나눠 굴립니다.",
        )
        ChordPattern.HEMIOLA -> ChordText(
            name = "셋을 둘로 세기",
            term = "헤미올라",
            reason = "3박자 두 마디를 2박씩 세 번으로 묶습니다.",
        )
        ChordPattern.THREE_AGAINST_TWO -> ChordText(
            name = "셋 대 둘",
            term = "폴리리듬, 3 대 2",
            reason = "위는 셋, 아래는 둘로 같은 시간을 나눕니다.",
        )
        ChordPattern.FOUR_AGAINST_THREE -> ChordText(
            name = "넷 대 셋",
            term = "폴리리듬, 4 대 3",
            reason = "위는 넷, 아래는 셋으로 같은 시간을 나눕니다. 첫 음에서만 만나고 나머지는 모두 엇갈립니다.",
        )
        ChordPattern.POLYMETER -> ChordText(
            name = "셋과 넷을 겹쳐 세기",
            term = "폴리미터",
            reason = "위는 세 칸, 아래는 네 칸짜리 모양을 되풀이해 어긋나다 다시 만납니다.",
        )
        ChordPattern.FIVE_FOUR -> ChordText(
            name = "다섯으로 세기",
            term = "홀수 박자, 5/4",
            reason = "셋과 둘로 묶어 칩니다.",
        )
        ChordPattern.SEVEN_EIGHT -> ChordText(
            name = "일곱으로 세기",
            term = "홀수 박자, 7/8",
            reason = "둘, 둘, 셋으로 묶어 칩니다.",
        )
        ChordPattern.DISPLACEMENT -> ChordText(
            name = "자리 옮기기",
            term = "리듬 이동",
            reason = "같은 리듬이 되풀이될 때마다 반 박씩 밀립니다.",
        )
        ChordPattern.FRENCH_OVERTURE -> ChordText(
            name = "붙점으로 걷기",
            term = "프랑스풍 서곡",
            reason = "긴 음과 짧은 음이 번갈아 나오는 당당한 걸음입니다.",
        )
        ChordPattern.WALTZ -> ChordText(
            name = "왈츠",
            term = "3박자 춤곡",
            reason = "첫 박이 세고 뒤의 두 박이 가볍습니다.",
        )
        ChordPattern.MAZURKA -> ChordText(
            name = "마주르카",
            term = "폴란드의 3박자 춤곡",
            reason = "첫 박은 붙점 리듬이고, 둘째나 셋째 박이 셉니다.",
        )
        ChordPattern.MINUET -> ChordText(
            name = "미뉴에트",
            term = "프랑스의 3박자 춤곡",
            reason = "두 마디를 한 묶음으로 고르고 가볍게 걷습니다.",
        )
        ChordPattern.POLONAISE -> ChordText(
            name = "폴로네즈",
            term = "폴란드의 행진 춤곡",
            reason = "8분음표 하나와 16분음표 둘로 당당하게 시작합니다.",
        )
        ChordPattern.HABANERA -> ChordText(
            name = "하바네라",
            term = "탱고의 바탕이 된 쿠바 춤곡",
            reason = "붙점 리듬 뒤에 고른 두 음이 따라옵니다.",
        )
        ChordPattern.OSTINATO -> ChordText(
            name = "같은 모양 되풀이하기",
            term = "오스티나토",
            reason = "첫 화음의 짧은 모양이 바뀌지 않고 되풀이됩니다.",
        )
        ChordPattern.PHASE -> ChordText(
            name = "어긋나게 하기",
            term = "위상 이동",
            reason = "같은 가락 둘이 조금씩 어긋났다가 다시 만납니다.",
        )
        ChordPattern.TWELVE_TONE_ROW -> ChordText(
            name = "열두 음 줄 세우기",
            term = "12음 기법",
            reason = "나온 순서대로 음을 세우고 안 나온 음을 채워 한 번씩만 씁니다. 그다음 거꾸로 갑니다.",
        )
        ChordPattern.TOTAL_SERIALISM -> ChordText(
            name = "길이와 세기까지 줄 세우기",
            term = "총렬주의",
            reason = "음의 높이뿐 아니라 길이와 세기도 같은 줄이 정합니다.",
        )
        ChordPattern.ALEATORIC -> ChordText(
            name = "우연에 맡기기",
            term = "우연성 음악",
            reason = "누를 때마다 순서와 길이가 달라집니다.",
        )
        ChordPattern.STOCHASTIC -> ChordText(
            name = "구름처럼 흩뿌리기",
            term = "확률 음악",
            reason = "어떤 음이 언제 나올지 확률로만 정합니다. 가운데로 갈수록 촘촘해집니다.",
        )
        ChordPattern.CELLULAR_AUTOMATON -> ChordText(
            name = "규칙이 대신 짓기",
            term = "알고리즘 작곡",
            reason = "켜짐과 꺼짐을 정하는 규칙 하나가 다음 음들을 스스로 만들어 갑니다.",
        )
        ChordPattern.AMBIENT -> ChordText(
            name = "공기처럼 번지기",
            term = "앰비언트",
            reason = "박자를 지우고 긴 음을 하나씩 겹쳐 둡니다.",
        )
        ChordPattern.HARMONIC_SERIES -> ChordText(
            name = "배음으로 쌓기",
            term = "스펙트럼 음악",
            reason = "저음 하나에 숨은 배음을 차례로 쌓습니다. 몇은 건반 사이의 음입니다.",
        )
        ChordPattern.QUARTER_TONES -> ChordText(
            name = "건반 사이로 걷기",
            term = "사분음",
            reason = "맨 윗소리가 반음의 절반씩 오르내립니다. 피아노에는 없는 음입니다.",
        )
        ChordPattern.TINTINNABULI -> ChordText(
            name = "종소리처럼 울리기",
            term = "틴티나불리",
            reason = "한 성부는 음계를 걷고 다른 성부는 화음의 음만 울립니다.",
        )
    }
