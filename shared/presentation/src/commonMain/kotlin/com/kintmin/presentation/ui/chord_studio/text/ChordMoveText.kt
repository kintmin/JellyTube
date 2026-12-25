package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.ChordMove
import com.kintmin.presentation.extension.ChordText

/** 앞 화음에서 넘어갈 때 어떻게 들리고 왜 그런지. 시작음을 옮겨도 맞도록 음 이름은 적지 않는다. */
internal val ChordMove.text: ChordText
    get() = when (this) {
        ChordMove.MINOR_PLAGAL_RETURN -> ChordText(
            name = "옛 영화처럼 끝맺는",
            term = "단버금딸림에서 처음으로",
            reason = "단버금딸림화음의 3도가 반음 내려와 처음 화음의 5도에 닿습니다. 영화 음악을 살핀 연구가 그리움을 부르는 끝맺음으로 꼽았습니다.",
        )
        ChordMove.AUTHENTIC_CADENCE -> ChordText(
            name = "집에 돌아온 듯한",
            term = "바른마침",
            reason = "트라이톤을 이루던 두 음이 반음씩 움직여 풀립니다. 서양 음악의 대표적인 끝맺음입니다.",
        )
        ChordMove.MINOR_AUTHENTIC_CADENCE -> ChordText(
            name = "어두운 집에 돌아온",
            term = "단조의 바른마침",
            reason = "바른마침과 같은 힘으로 돌아오는데, 닿는 곳이 단3화음이라 어둡습니다.",
        )
        ChordMove.TRITONE_SUBSTITUTION -> ChordText(
            name = "매끄럽게 미끄러지는",
            term = "트라이톤 대리",
            reason = "5도 아래로 풀리는 대신 반음 아래로 미끄러집니다. 반 옥타브 떨어진 속7화음과 트라이톤이 같아서 가능한 길입니다.",
        )
        ChordMove.LEADING_TONE_TO_MAJOR -> ChordText(
            name = "숨이 트이는",
            term = "이끎음의 해결",
            reason = "감화음의 근음이 반음 올라가 새 화음의 근음이 됩니다. 조여 있던 트라이톤도 함께 풀립니다.",
        )
        ChordMove.LEADING_TONE_TO_MINOR -> ChordText(
            name = "쓸쓸히 잦아드는",
            term = "이끎음의 해결",
            reason = "감화음의 근음이 반음 올라가 풀리는데, 닿는 곳이 단3화음이라 잦아드는 듯합니다.",
        )
        ChordMove.AUGMENTED_RESOLUTION -> ChordText(
            name = "길을 찾은 듯한",
            term = "증3화음의 해결",
            reason = "반음 올라가 있던 5도가 반음 더 올라가 새 화음의 3도에 닿습니다.",
        )
        ChordMove.AUGMENTED_SIXTH_RESOLUTION -> ChordText(
            name = "양쪽으로 벌어지며 풀리는",
            term = "증6화음의 해결",
            reason = "증6도로 벌어진 두 음이 서로 반대쪽으로 반음씩 더 벌어져 옥타브가 됩니다.",
        )
        ChordMove.TRISTAN_PROGRESSION -> ChordText(
            name = "풀리지 않은 채 머무는",
            term = "트리스탄의 진행",
            reason = "반음 내려오며 풀릴 듯하지만 닿은 곳도 속7화음이라 긴장이 남습니다. 바그너의 '트리스탄과 이졸데' 첫머리입니다.",
        )
        ChordMove.SUSPENSION_RESOLUTION -> ChordText(
            name = "미뤄 둔 대답을 하는",
            term = "계류음의 해결",
            reason = "붙잡아 둔 4도가 반음 내려와 3도에 앉습니다.",
        )
        ChordMove.DOMINANT_SUSPENSION_RESOLUTION -> ChordText(
            name = "한 발 더 다가서는",
            term = "계류음의 해결",
            reason = "붙잡아 둔 4도가 3도로 내려오면서 트라이톤이 생깁니다. 풀리는 듯하다가 다음 화음을 더 세게 부릅니다.",
        )
        ChordMove.SUSPENDED_CADENCE -> ChordText(
            name = "문이 열리는",
            term = "바른마침",
            reason = "근음은 바른마침처럼 5도를 내려오지만 트라이톤이 없어 부드럽게 닿습니다.",
        )
        ChordMove.SUSPENDED_NINTH_CADENCE -> ChordText(
            name = "뭍에 닿는",
            term = "바른마침",
            reason = "9sus4 화음에서 장9화음으로 풀립니다. 두 화음 모두 트라이톤이 없어 끝까지 부드럽습니다.",
        )
        ChordMove.RETURN -> ChordText(
            name = "처음으로 돌아오는",
            term = "처음 화음으로 돌아가기",
            reason = "처음 들은 화음이 다시 울려 한 바퀴를 마친 느낌이 납니다.",
        )
        ChordMove.DOMINANT -> ChordText(
            name = "시원하게 뻗는",
            term = "딸림화음",
            reason = "5도 위의 장3화음입니다. 앞 화음의 5도가 새 화음의 근음이 되어 자연스럽게 이어집니다.",
        )
        ChordMove.DOMINANT_SEVENTH -> ChordText(
            name = "돌아가고 싶어지는",
            term = "딸림7화음",
            reason = "5도 위의 장3화음에 7도를 얹었습니다. 트라이톤이 생겨 앞 화음으로 되돌아가고 싶게 만듭니다.",
        )
        ChordMove.SUBDOMINANT -> ChordText(
            name = "마음이 놓이는",
            term = "버금딸림화음",
            reason = "5도 아래의 장3화음입니다. 앞 화음의 근음이 새 화음의 5도로 남아 받쳐 줍니다.",
        )
        ChordMove.SUPERTONIC -> ChordText(
            name = "나긋하게 옮겨 가는",
            term = "2도의 단3화음",
            reason = "온음 위의 단3화음입니다. 버금딸림화음과 음 둘을 나눠 가져, 그 자리에 대신 놓고 딸림화음으로 넘어가곤 합니다.",
        )
        ChordMove.SUPERTONIC_NINTH -> ChordText(
            name = "밤거리로 접어드는",
            term = "2도의 단9화음",
            reason = "온음 위의 단9화음입니다. 재즈에서 딸림화음으로 넘어가기 전에 자주 놓는 자리입니다.",
        )
        ChordMove.RELATIVE_MINOR -> ChordText(
            name = "살짝 그늘지는",
            term = "나란한조의 화음",
            reason = "앞 화음의 근음과 3도를 그대로 가진 단3화음입니다. 밝던 화음에 살짝 그늘만 집니다.",
        )
        ChordMove.MEDIANT -> ChordText(
            name = "무언가를 잃은 듯한",
            term = "3도 위의 단3화음",
            reason = "중심이던 근음이 빠지고 그 위의 두 음이 남습니다. 영화 음악을 살핀 연구가 상실의 장면에서 자주 찾은 진행입니다.",
        )
        ChordMove.BORROWED_SUBDOMINANT -> ChordText(
            name = "달콤하고 쌉싸름한",
            term = "단조에서 빌려 온 화음",
            reason = "5도 아래의 단3화음입니다. 장조라면 장3화음이 올 자리에 단조의 화음을 빌려 와, 밝은 데에 그늘이 집니다.",
        )
        ChordMove.PARALLEL_MINOR -> ChordText(
            name = "한순간에 어두워지는",
            term = "가운데 음만 반음 내리기",
            reason = "같은 근음 위에서 3도를 반음 내린 단3화음입니다. 자리는 그대로인데 빛만 꺼집니다.",
        )
        ChordMove.LYDIAN_SUPERTONIC -> ChordText(
            name = "하늘로 떠오르는",
            term = "리디아 선법의 2도 화음",
            reason = "온음 위의 장3화음입니다. 장음계보다 반음 높은 4도가 들어 있어 떠오르는 것처럼 들립니다.",
        )
        ChordMove.MIXOLYDIAN_DOMINANT -> ChordText(
            name = "차갑게 식는",
            term = "믹솔리디아 선법의 5도 화음",
            reason = "5도 위의 단3화음입니다. 되돌아가게 하는 이끎음이 반음 낮아져 덤덤하게 들립니다.",
        )
        ChordMove.FLAT_SEVENTH -> ChordText(
            name = "당당하게 밀고 나가는",
            term = "반음 내린 7도의 화음",
            reason = "온음 아래의 장3화음입니다. 장음계에는 없지만, 록 곡을 센 연구에서 네 번째로 많이 나온 자리입니다.",
        )
        ChordMove.BLUES_SUBDOMINANT -> ChordText(
            name = "끈적하게 눌러앉는",
            term = "블루스의 4도 화음",
            reason = "5도 아래의 속7화음입니다. 블루스는 버금딸림 자리까지 속7화음으로 쳐서 긴장을 풀지 않고 눌러앉습니다.",
        )
        ChordMove.CHROMATIC_SUBMEDIANT -> ChordText(
            name = "동화처럼 색이 바뀌는",
            term = "반음계적 중음",
            reason = "장3도 아래의 장3화음입니다. 앞 화음의 근음은 남고 3도와 5도가 반음씩 움직여, 밝은 채로 색만 바뀝니다.",
        )
        ChordMove.CHROMATIC_MEDIANT -> ChordText(
            name = "다른 세계가 비치는",
            term = "반음계적 중음",
            reason = "장3도 위의 장3화음입니다. 앞 화음의 3도는 남고 근음과 5도가 반음씩 움직여, 같은 밝음인데 다른 곳이 비칩니다.",
        )
        ChordMove.HEXATONIC_POLE_OF_MAJOR -> ChordText(
            name = "기괴하게 뒤집히는",
            term = "헥사토닉 폴",
            reason = "장3도 아래의 단3화음입니다. 3화음끼리 견주면 세 음이 모두 반음씩 움직여 남는 음이 없습니다. 가까이 움직였는데 먼 곳에 닿아 기괴합니다.",
        )
        ChordMove.TRITONE_SHIFT -> ChordText(
            name = "우주처럼 먼",
            term = "트라이톤 이동",
            reason = "반 옥타브 떨어진 장3화음입니다. 영화 음악을 살핀 연구가 우주가 나오는 장면에서 자주 찾은 진행입니다.",
        )
        ChordMove.RELATIVE_MAJOR -> ChordText(
            name = "빛이 드는",
            term = "나란한조의 화음",
            reason = "단3도 위의 장3화음입니다. 앞 화음의 3도와 5도를 그대로 가져와 빛만 듭니다.",
        )
        ChordMove.PICARDY_THIRD -> ChordText(
            name = "구름이 걷히는",
            term = "피카르디 3도",
            reason = "같은 근음 위에서 3도를 반음 올린 장3화음입니다. 바로크 시대의 단조 곡은 이렇게 밝게 끝나곤 했습니다.",
        )
        ChordMove.SUBMEDIANT_OF_MINOR -> ChordText(
            name = "문득 따뜻해지는",
            term = "6도의 장3화음",
            reason = "장3도 아래의 장3화음입니다. 앞 화음의 근음과 3도를 그대로 가져와 어둡던 소리가 따뜻해집니다.",
        )
        ChordMove.SUBMEDIANT_SEVENTH_OF_MINOR -> ChordText(
            name = "옛일이 떠오르는",
            term = "아래로 3도 하나 더 쌓기",
            reason = "앞 화음 아래에 3도를 하나 더 쌓은 장7화음입니다. 듣던 3화음이 그대로 들어 있어 지난 일을 돌아보는 듯합니다.",
        )
        ChordMove.SUBDOMINANT_OF_MINOR -> ChordText(
            name = "더 깊이 가라앉는",
            term = "버금딸림화음",
            reason = "5도 아래의 단3화음입니다. 앞 화음의 근음이 5도로 남고 어두운 빛깔이 이어집니다.",
        )
        ChordMove.MINOR_DOMINANT -> ChordText(
            name = "차갑게 식는",
            term = "자연단음계의 5도 화음",
            reason = "5도 위의 단3화음입니다. 되돌아가게 하는 이끎음이 없어 덤덤하게 멀어집니다.",
        )
        ChordMove.SUBTONIC -> ChordText(
            name = "앞으로 나아가는",
            term = "자연단음계의 7도 화음",
            reason = "온음 아래의 장3화음입니다. 반음으로 끌어당기는 음이 없어 걸어 나가듯 힘이 붙습니다.",
        )
        ChordMove.SUPERTONIC_OF_MINOR -> ChordText(
            name = "골목을 돌아서는",
            term = "단조의 2도 화음",
            reason = "온음 위의 반감7화음입니다. 단조의 재즈가 딸림화음으로 넘어가기 전에 놓는 자리입니다.",
        )
        ChordMove.DORIAN_SUBDOMINANT -> ChordText(
            name = "다른 세계로 들어서는",
            term = "도리아 선법의 4도 화음",
            reason = "5도 아래의 장3화음입니다. 단조라면 어두웠을 자리가 밝아집니다. 영화 음악을 살핀 연구가 경이로운 장면에서 찾은 진행입니다.",
        )
        ChordMove.DORIAN_NINTH -> ChordText(
            name = "어깨를 흔드는",
            term = "도리아의 4도, 또는 2-5",
            reason = "5도 아래의 속9화음입니다. 소울은 이 두 화음을 풀지 않고 오가며 곡을 끌고 갑니다. 재즈는 한 번 더 5도 아래의 장화음으로 내려가 2-5-1로 풉니다.",
        )
        ChordMove.NEAPOLITAN -> ChordText(
            name = "무겁게 내려앉는",
            term = "나폴리 화음",
            reason = "반음 위의 장3화음입니다. 밝은 화음인데 단조의 으뜸음을 바로 위에서 눌러 더 무겁게 들립니다.",
        )
        ChordMove.TARNHELM -> ChordText(
            name = "마법처럼 불길한",
            term = "타른헬름 진행",
            reason = "장3도 아래의 단3화음입니다. 바그너의 '라인의 황금'에서 모습을 바꾸는 투구 타른헬름이 이 진행으로 나옵니다.",
        )
        ChordMove.HEXATONIC_POLE_OF_MINOR -> ChordText(
            name = "현실이 뒤집히는",
            term = "헥사토닉 폴",
            reason = "장3도 위의 장3화음입니다. 3화음끼리 견주면 세 음이 모두 반음씩 움직여 남는 음이 없습니다. 어디가 중심인지 알 수 없게 됩니다.",
        )
        ChordMove.DECEPTIVE_CADENCE -> ChordText(
            name = "기대를 살짝 비켜 가는",
            term = "거짓마침",
            reason = "풀릴 것 같던 장3화음 대신, 그 화음과 음 둘을 나눠 가진 단3화음에 닿습니다.",
        )
        ChordMove.MINOR_DECEPTIVE_CADENCE -> ChordText(
            name = "엉뚱한 곳에 닿는",
            term = "단조의 거짓마침",
            reason = "단3화음으로 풀릴 것 같은데 근음이 반음만 올라간 장3화음에 닿습니다.",
        )
        ChordMove.DOMINANT_CYCLE -> ChordText(
            name = "멈추지 않고 굴러가는",
            term = "5도씩 도는 속7화음",
            reason = "풀리는 대신 5도 아래의 다른 속7화음으로 넘어갑니다. 트라이톤의 두 음이 나란히 반음씩 내려가 긴장이 이어집니다.",
        )
        ChordMove.BLUES_FIVE_TO_FOUR -> ChordText(
            name = "털썩 내려앉는",
            term = "블루스의 5도에서 4도로",
            reason = "온음 아래의 속7화음입니다. 클래식 화성은 피하던 걸음인데, 블루스는 아홉째와 열째 마디에서 이렇게 움직입니다.",
        )
        ChordMove.TWO_FIVE -> ChordText(
            name = "집이 가까워지는",
            term = "2-5 진행, 투파이브",
            reason = "5도 아래의 속7화음입니다. 앞 화음의 근음과 3도가 새 화음의 5도와 7도로 남아 매끄럽습니다. 한 번 더 5도 아래의 장화음으로 내려가면 재즈에서 가장 흔한 2-5-1이 됩니다.",
        )
        ChordMove.MINOR_TWO_FIVE -> ChordText(
            name = "한 겹 더 조여 오는",
            term = "단조의 2-5 진행",
            reason = "4도 위의 속7화음입니다. 트라이톤이 든 화음 뒤에 또 트라이톤이 와서 한 번 더 조입니다.",
        )
        ChordMove.HOME_DOMINANT -> ChordText(
            name = "돌아갈 채비를 하는",
            term = "처음 화음의 딸림7화음",
            reason = "처음 화음의 5도 위에 있는 속7화음입니다. 여기서 처음 화음으로 가면 바른마침이 됩니다.",
        )
        ChordMove.AUGMENTED_TO_MINOR -> ChordText(
            name = "그림자에 닿는",
            term = "한 음만 반음 올리기",
            reason = "증3화음의 5도를 반음 올리면 단3화음이 됩니다. 나머지 두 음은 그대로입니다.",
        )
        ChordMove.NEAREST_MAJOR -> ChordText(
            name = "가까운 빛으로 풀리는",
            term = "성부 진행",
            reason = "정해진 갈 곳이 없는 화음이라, 음들이 가장 적게 움직여 닿는 장3화음을 골랐습니다.",
        )
        ChordMove.NEAREST_MINOR -> ChordText(
            name = "가까운 그늘로 풀리는",
            term = "성부 진행",
            reason = "정해진 갈 곳이 없는 화음이라, 음들이 가장 적게 움직여 닿는 단3화음을 골랐습니다.",
        )
        ChordMove.PLANING_UP -> ChordText(
            name = "통째로 미끄러지는",
            term = "평행 이동",
            reason = "모양을 그대로 둔 채 온음 올립니다. 드뷔시는 이렇게 화음을 풀지 않고 색처럼 옮겼습니다.",
        )
        ChordMove.PLANING_DOWN -> ChordText(
            name = "통째로 반음 내려앉는",
            term = "평행 이동",
            reason = "모양을 그대로 둔 채 반음 내립니다. 모든 음이 나란히 내려앉아 발밑이 꺼지는 듯합니다.",
        )
        ChordMove.TWELVE_TONE -> ChordText(
            name = "아직 안 쓴 음으로 건너가는",
            term = "12음 기법의 생각",
            reason = "지금까지 나온 음을 하나도 되풀이하지 않는 3화음입니다. 열두 음을 모두 쓰기 전에는 되돌아가지 않는 12음 기법을 본떴습니다.",
        )
    }
